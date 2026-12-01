public Result<AssociatedDatasetId, ConnectDatasetError> connectDataset(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) {

  validateConnectRequest(projectId, sourceType, externalHandleValue, connectedByUserId);

  ConnectionOutcome<ResourceMetadata> preparation = prepareConnection(
      projectId,
      instanceId,
      externalHandleValue,
      connectedByUserId);

  if (preparation.isFailure()) {
    return Result.fromError(preparation.error());
  }

  List<DomainEvent> domainEvents = startCollectingDomainEvents();

  ConnectionOutcome<AssociatedDataset> connection = createAndSaveDataset(
      projectId,
      sourceType,
      externalHandleValue,
      preparation.value(),
      connectedByUserId,
      experimentId);

  if (connection.isFailure()) {
    return Result.fromError(connection.error());
  }

  AssociatedDataset dataset = connection.value();
  forwardDomainEvents(domainEvents, projectId);

  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return Result.fromValue(dataset.id());
}

private void validateConnectRequest(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    String connectedByUserId) {

  Objects.requireNonNull(projectId, "projectId must not be null");
  Objects.requireNonNull(sourceType, "sourceType must not be null");
  Objects.requireNonNull(externalHandleValue, "externalHandleValue must not be null");
  Objects.requireNonNull(connectedByUserId, "connectedByUserId must not be null");
}

private ConnectionOutcome<ResourceMetadata> prepareConnection(
    ProjectId projectId,
    String instanceId,
    String externalHandleValue,
    String connectedByUserId) {

  ConnectionOutcome<InstanceConfig> config = findInstanceConfig(instanceId);
  if (config.isFailure()) {
    return ConnectionOutcome.failure(config.error());
  }

  ConnectionOutcome<ResourceMetadata> metadata = findResourceMetadata(
      externalHandleValue,
      instanceId,
      config.value(),
      connectedByUserId);

  if (metadata.isFailure()) {
    return metadata;
  }

  ConnectDatasetError duplicateCheckError =
      checkForDuplicateConnection(projectId, metadata.value());

  if (duplicateCheckError != null) {
    return ConnectionOutcome.failure(duplicateCheckError);
  }

  return metadata;
}

private ConnectionOutcome<InstanceConfig> findInstanceConfig(String instanceId) {
  try {
    return ConnectionOutcome.success(resolveInstanceConfig(instanceId));
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    return ConnectionOutcome.failure(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private ConnectionOutcome<ResourceMetadata> findResourceMetadata(
    String externalHandleValue,
    String instanceId,
    InstanceConfig config,
    String connectedByUserId) {

  Optional<ResourceMetadata> metadata;

  try {
    metadata = datasetSource.resolveMetadata(
        externalHandleValue,
        config,
        connectedByUserId);
  } catch (DatasetResolveException e) {
    log.error(
        "Failed to resolve metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        e);
    return ConnectionOutcome.failure(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception e) {
    log.error(
        "Unexpected error resolving metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        e);
    return ConnectionOutcome.failure(ConnectDatasetError.RECORD_NOT_FOUND);
  }

  if (metadata.isEmpty()) {
    log.warn("Record %s not found on instance %s"
        .formatted(externalHandleValue, instanceId));
    return ConnectionOutcome.failure(ConnectDatasetError.RECORD_NOT_FOUND);
  }

  return ConnectionOutcome.success(metadata.get());
}

@Nullable
private ConnectDatasetError checkForDuplicateConnection(
    ProjectId projectId,
    ResourceMetadata metadata) {

  try {
    if (!associatedDatasetRepository.isActiveConnectionPresent(
        projectId,
        metadata.pid())) {
      return null;
    }

    log.info("Dataset with PID %s is already connected to project %s — skipping"
        .formatted(metadata.pid(), projectId));
    return ConnectDatasetError.ALREADY_CONNECTED;
  } catch (Exception e) {
    log.error(
        "Duplicate-check query failed for project %s / PID %s"
            .formatted(projectId, metadata.pid()),
        e);
    return ConnectDatasetError.CONNECT_FAILED;
  }
}

private List<DomainEvent> startCollectingDomainEvents() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();

  dispatcher.reset();
  dispatcher.subscribe(new ConnectedEventCollectorSubscriber(domainEvents));

  return domainEvents;
}

private ConnectionOutcome<AssociatedDataset> createAndSaveDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {

  ConnectionOutcome<AssociatedDataset> creation = createDataset(
      projectId,
      sourceType,
      externalHandleValue,
      metadata,
      connectedByUserId,
      experimentId);

  if (creation.isFailure()) {
    return creation;
  }

  return saveDataset(creation.value(), projectId);
}

private ConnectionOutcome<AssociatedDataset> createDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {

  try {
    AssociatedDataset dataset = AssociatedDataset.connect(
        projectId,
        sourceType,
        new ExternalHandle(externalHandleValue),
        metadata,
        connectedByUserId,
        experimentId);

    return ConnectionOutcome.success(dataset);
  } catch (Exception e) {
    log.error("Failed to create associated dataset aggregate", e);
    return ConnectionOutcome.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private ConnectionOutcome<AssociatedDataset> saveDataset(
    AssociatedDataset dataset,
    ProjectId projectId) {

  try {
    associatedDatasetRepository.save(dataset);
    return ConnectionOutcome.success(dataset);
  } catch (Exception e) {
    log.error(
        "Failed to persist associated dataset for project %s".formatted(projectId),
        e);
    return ConnectionOutcome.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private void forwardDomainEvents(
    List<DomainEvent> domainEvents,
    ProjectId projectId) {

  try {
    DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
    domainEvents.forEach(dispatcher::dispatch);
  } catch (Exception e) {
    log.warn(
        "Event dispatch failed while forwarding domain event "
            + "after dataset connection on project %s; the connection "
                .formatted(projectId)
            + "itself succeeded, but collaborators may not have been "
            + "notified: %s".formatted(e.getMessage()));
  }
}

private static final class ConnectionOutcome<T> {

  private final T value;
  private final ConnectDatasetError error;

  private ConnectionOutcome(T value, ConnectDatasetError error) {
    this.value = value;
    this.error = error;
  }

  private static <T> ConnectionOutcome<T> success(T value) {
    return new ConnectionOutcome<>(Objects.requireNonNull(value), null);
  }

  private static <T> ConnectionOutcome<T> failure(
      ConnectDatasetError error) {

    return new ConnectionOutcome<>(null, Objects.requireNonNull(error));
  }

  private boolean isFailure() {
    return error != null;
  }

  private T value() {
    return value;
  }

  private ConnectDatasetError error() {
    return error;
  }
}