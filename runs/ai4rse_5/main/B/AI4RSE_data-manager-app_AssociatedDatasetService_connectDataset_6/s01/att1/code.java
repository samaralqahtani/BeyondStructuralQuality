public Result<AssociatedDatasetId, ConnectDatasetError> connectDataset(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) {

  Objects.requireNonNull(projectId, "projectId must not be null");
  Objects.requireNonNull(sourceType, "sourceType must not be null");
  Objects.requireNonNull(externalHandleValue, "externalHandleValue must not be null");
  Objects.requireNonNull(connectedByUserId, "connectedByUserId must not be null");

  try {
    return Result.fromValue(performConnection(
        projectId,
        sourceType,
        instanceId,
        externalHandleValue,
        experimentId,
        connectedByUserId));
  } catch (ConnectDatasetFailure failure) {
    return Result.fromError(failure.error());
  }
}

private AssociatedDatasetId performConnection(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) throws ConnectDatasetFailure {

  InstanceConfig config = requireInstanceConfig(instanceId);
  ResourceMetadata metadata =
      requireMetadata(externalHandleValue, config, instanceId, connectedByUserId);

  ensureNotAlreadyConnected(projectId, metadata);

  List<DomainEvent> domainEvents = initializeEventCollection();
  AssociatedDataset dataset = createDataset(
      projectId,
      sourceType,
      externalHandleValue,
      metadata,
      connectedByUserId,
      experimentId);

  persistDataset(dataset, projectId);
  dispatchEvents(domainEvents, projectId);

  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return dataset.id();
}

private InstanceConfig requireInstanceConfig(String instanceId)
    throws ConnectDatasetFailure {

  try {
    return resolveInstanceConfig(instanceId);
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    throw new ConnectDatasetFailure(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private ResourceMetadata requireMetadata(
    String externalHandleValue,
    InstanceConfig config,
    String instanceId,
    String connectedByUserId) throws ConnectDatasetFailure {

  Optional<ResourceMetadata> metadata;

  try {
    metadata = datasetSource.resolveMetadata(
        externalHandleValue, config, connectedByUserId);
  } catch (DatasetResolveException e) {
    log.error(
        "Failed to resolve metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        e);
    throw new ConnectDatasetFailure(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception e) {
    log.error(
        "Unexpected error resolving metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        e);
    throw new ConnectDatasetFailure(ConnectDatasetError.RECORD_NOT_FOUND);
  }

  return metadata.orElseThrow(() -> {
    log.warn("Record %s not found on instance %s"
        .formatted(externalHandleValue, instanceId));
    return new ConnectDatasetFailure(ConnectDatasetError.RECORD_NOT_FOUND);
  });
}

private void ensureNotAlreadyConnected(
    ProjectId projectId,
    ResourceMetadata metadata) throws ConnectDatasetFailure {

  boolean alreadyConnected;

  try {
    alreadyConnected = associatedDatasetRepository.isActiveConnectionPresent(
        projectId, metadata.pid());
  } catch (Exception e) {
    log.error(
        "Duplicate-check query failed for project %s / PID %s"
            .formatted(projectId, metadata.pid()),
        e);
    throw new ConnectDatasetFailure(ConnectDatasetError.CONNECT_FAILED);
  }

  if (alreadyConnected) {
    log.info(
        "Dataset with PID %s is already connected to project %s — skipping"
            .formatted(metadata.pid(), projectId));
    throw new ConnectDatasetFailure(ConnectDatasetError.ALREADY_CONNECTED);
  }
}

private List<DomainEvent> initializeEventCollection() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();

  dispatcher.reset();
  dispatcher.subscribe(new ConnectedEventCollectorSubscriber(domainEvents));

  return domainEvents;
}

private AssociatedDataset createDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) throws ConnectDatasetFailure {

  try {
    return AssociatedDataset.connect(
        projectId,
        sourceType,
        new ExternalHandle(externalHandleValue),
        metadata,
        connectedByUserId,
        experimentId);
  } catch (Exception e) {
    log.error("Failed to create associated dataset aggregate", e);
    throw new ConnectDatasetFailure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private void persistDataset(
    AssociatedDataset dataset,
    ProjectId projectId) throws ConnectDatasetFailure {

  try {
    associatedDatasetRepository.save(dataset);
  } catch (Exception e) {
    log.error(
        "Failed to persist associated dataset for project %s".formatted(projectId),
        e);
    throw new ConnectDatasetFailure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private void dispatchEvents(
    List<DomainEvent> domainEvents,
    ProjectId projectId) {

  try {
    DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
    domainEvents.forEach(dispatcher::dispatch);
  } catch (Exception e) {
    log.warn(
        "Event dispatch failed while forwarding domain event after dataset "
            + "connection on project %s; the connection itself succeeded, "
                .formatted(projectId)
            + "but collaborators may not have been notified: %s"
                .formatted(e.getMessage()));
  }
}

private static final class ConnectDatasetFailure extends Exception {

  private static final long serialVersionUID = 1L;

  private final ConnectDatasetError error;

  private ConnectDatasetFailure(ConnectDatasetError error) {
    super(error.name());
    this.error = error;
  }

  private ConnectDatasetError error() {
    return error;
  }
}