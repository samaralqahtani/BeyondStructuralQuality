public Result<AssociatedDatasetId, ConnectDatasetError> connectDataset(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) {

  validateConnectDatasetArguments(
      projectId, sourceType, externalHandleValue, connectedByUserId);

  Outcome<ResourceMetadata> preparation = prepareDatasetConnection(
      projectId, instanceId, externalHandleValue, connectedByUserId);

  if (preparation.failed()) {
    return Result.fromError(preparation.error());
  }

  List<DomainEvent> domainEvents = initializeDomainEventCollection();

  Outcome<AssociatedDataset> connection = createAndPersistDataset(
      projectId,
      sourceType,
      externalHandleValue,
      preparation.value(),
      connectedByUserId,
      experimentId);

  if (connection.failed()) {
    return Result.fromError(connection.error());
  }

  AssociatedDataset dataset = connection.value();
  dispatchDomainEvents(domainEvents, projectId);

  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return Result.fromValue(dataset.id());
}

private void validateConnectDatasetArguments(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    String connectedByUserId) {

  Objects.requireNonNull(projectId, "projectId must not be null");
  Objects.requireNonNull(sourceType, "sourceType must not be null");
  Objects.requireNonNull(externalHandleValue, "externalHandleValue must not be null");
  Objects.requireNonNull(connectedByUserId, "connectedByUserId must not be null");
}

private Outcome<ResourceMetadata> prepareDatasetConnection(
    ProjectId projectId,
    String instanceId,
    String externalHandleValue,
    String connectedByUserId) {

  Outcome<InstanceConfig> config = loadInstanceConfig(instanceId);
  if (config.failed()) {
    return Outcome.failure(config.error());
  }

  Outcome<ResourceMetadata> metadata = loadResourceMetadata(
      externalHandleValue,
      instanceId,
      config.value(),
      connectedByUserId);

  if (metadata.failed()) {
    return metadata;
  }

  ConnectDatasetError duplicateError =
      findDuplicateConnectionError(projectId, metadata.value());

  return duplicateError == null
      ? metadata
      : Outcome.failure(duplicateError);
}

private Outcome<InstanceConfig> loadInstanceConfig(String instanceId) {
  try {
    return Outcome.success(resolveInstanceConfig(instanceId));
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    return Outcome.failure(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private Outcome<ResourceMetadata> loadResourceMetadata(
    String externalHandleValue,
    String instanceId,
    InstanceConfig config,
    String connectedByUserId) {

  try {
    Optional<ResourceMetadata> metadata = datasetSource.resolveMetadata(
        externalHandleValue, config, connectedByUserId);

    if (metadata.isEmpty()) {
      log.warn("Record %s not found on instance %s"
          .formatted(externalHandleValue, instanceId));
      return Outcome.failure(ConnectDatasetError.RECORD_NOT_FOUND);
    }

    return Outcome.success(metadata.get());
  } catch (DatasetResolveException e) {
    log.error(
        "Failed to resolve metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        e);
    return Outcome.failure(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception e) {
    log.error(
        "Unexpected error resolving metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        e);
    return Outcome.failure(ConnectDatasetError.RECORD_NOT_FOUND);
  }
}

@Nullable
private ConnectDatasetError findDuplicateConnectionError(
    ProjectId projectId,
    ResourceMetadata metadata) {

  try {
    boolean alreadyConnected =
        associatedDatasetRepository.isActiveConnectionPresent(
            projectId, metadata.pid());

    if (!alreadyConnected) {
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

private List<DomainEvent> initializeDomainEventCollection() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();

  dispatcher.reset();
  dispatcher.subscribe(new ConnectedEventCollectorSubscriber(domainEvents));

  return domainEvents;
}

private Outcome<AssociatedDataset> createAndPersistDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {

  Outcome<AssociatedDataset> creation = createAssociatedDataset(
      projectId,
      sourceType,
      externalHandleValue,
      metadata,
      connectedByUserId,
      experimentId);

  if (creation.failed()) {
    return creation;
  }

  return persistAssociatedDataset(creation.value(), projectId);
}

private Outcome<AssociatedDataset> createAssociatedDataset(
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

    return Outcome.success(dataset);
  } catch (Exception e) {
    log.error("Failed to create associated dataset aggregate", e);
    return Outcome.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private Outcome<AssociatedDataset> persistAssociatedDataset(
    AssociatedDataset dataset,
    ProjectId projectId) {

  try {
    associatedDatasetRepository.save(dataset);
    return Outcome.success(dataset);
  } catch (Exception e) {
    log.error(
        "Failed to persist associated dataset for project %s".formatted(projectId),
        e);
    return Outcome.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private void dispatchDomainEvents(
    List<DomainEvent> domainEvents,
    ProjectId projectId) {

  try {
    DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
    domainEvents.forEach(dispatcher::dispatch);
  } catch (Exception e) {
    log.warn(
        ("Event dispatch failed while forwarding domain event after dataset "
            + "connection on project %s; the connection itself succeeded, "
            + "but collaborators may not have been notified: %s")
            .formatted(projectId, e.getMessage()));
  }
}

private record Outcome<T>(
    @Nullable T value,
    @Nullable ConnectDatasetError error) {

  private static <T> Outcome<T> success(T value) {
    return new Outcome<>(Objects.requireNonNull(value), null);
  }

  private static <T> Outcome<T> failure(ConnectDatasetError error) {
    return new Outcome<>(null, Objects.requireNonNull(error));
  }

  private boolean failed() {
    return error != null;
  }
}