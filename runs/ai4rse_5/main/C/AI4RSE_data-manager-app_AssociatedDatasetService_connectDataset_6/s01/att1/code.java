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
    InstanceConfig config = resolveConfig(instanceId);
    ResourceMetadata metadata =
        resolveMetadata(externalHandleValue, config, instanceId, connectedByUserId);

    ensureNotAlreadyConnected(projectId, metadata);

    List<DomainEvent> domainEvents = new ArrayList<>();
    prepareEventCollection(domainEvents);

    AssociatedDataset dataset = createDataset(
        projectId,
        sourceType,
        externalHandleValue,
        metadata,
        connectedByUserId,
        experimentId);

    persistDataset(dataset, projectId);
    forwardDomainEvents(domainEvents, projectId);

    log.info("Dataset %s connected to project %s by user %s"
        .formatted(dataset.id(), projectId, connectedByUserId));

    return Result.fromValue(dataset.id());
  } catch (ConnectDatasetFailure failure) {
    return Result.fromError(failure.error());
  }
}

private InstanceConfig resolveConfig(String instanceId) {
  try {
    return resolveInstanceConfig(instanceId);
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    throw new ConnectDatasetFailure(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private ResourceMetadata resolveMetadata(
    String externalHandleValue,
    InstanceConfig config,
    String instanceId,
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
    throw new ConnectDatasetFailure(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception e) {
    log.error(
        "Unexpected error resolving metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        e);
    throw new ConnectDatasetFailure(ConnectDatasetError.RECORD_NOT_FOUND);
  }

  return metadata.orElseThrow(() -> {
    log.warn(
        "Record %s not found on instance %s"
            .formatted(externalHandleValue, instanceId));
    return new ConnectDatasetFailure(ConnectDatasetError.RECORD_NOT_FOUND);
  });
}

private void ensureNotAlreadyConnected(
    ProjectId projectId,
    ResourceMetadata metadata) {

  boolean alreadyConnected;

  try {
    alreadyConnected = associatedDatasetRepository.isActiveConnectionPresent(
        projectId,
        metadata.pid());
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

private void prepareEventCollection(List<DomainEvent> domainEvents) {
  var localDispatcher = LocalDomainEventDispatcher.instance();
  localDispatcher.reset();
  localDispatcher.subscribe(new ConnectedEventCollectorSubscriber(domainEvents));
}

private AssociatedDataset createDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {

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
    ProjectId projectId) {

  try {
    associatedDatasetRepository.save(dataset);
  } catch (Exception e) {
    log.error(
        "Failed to persist associated dataset for project %s".formatted(projectId),
        e);
    throw new ConnectDatasetFailure(ConnectDatasetError.CONNECT_FAILED);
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
        ("Event dispatch failed while forwarding domain event after dataset "
            + "connection on project %s; the connection itself succeeded, "
            + "but collaborators may not have been notified: %s")
            .formatted(projectId, e.getMessage()));
  }
}

private static final class ConnectDatasetFailure extends RuntimeException {

  private final ConnectDatasetError error;

  private ConnectDatasetFailure(ConnectDatasetError error) {
    super(error.name());
    this.error = error;
  }

  private ConnectDatasetError error() {
    return error;
  }
}