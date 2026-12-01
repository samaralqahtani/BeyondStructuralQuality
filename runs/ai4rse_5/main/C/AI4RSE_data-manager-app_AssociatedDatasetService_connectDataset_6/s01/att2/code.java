public Result<AssociatedDatasetId, ConnectDatasetError> connectDataset(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) {

  validateConnectRequest(
      projectId, sourceType, externalHandleValue, connectedByUserId);

  try {
    InstanceConfig config = resolveDatasetInstance(instanceId);
    ResourceMetadata metadata = resolveDatasetMetadata(
        externalHandleValue, config, instanceId, connectedByUserId);

    verifyDatasetIsNotConnected(projectId, metadata);

    List<DomainEvent> domainEvents = prepareDomainEventCollection();
    AssociatedDataset dataset = createAssociatedDataset(
        projectId,
        sourceType,
        externalHandleValue,
        metadata,
        connectedByUserId,
        experimentId);

    saveAssociatedDataset(dataset, projectId);
    forwardDomainEvents(domainEvents, projectId);

    log.info(
        "Dataset %s connected to project %s by user %s"
            .formatted(dataset.id(), projectId, connectedByUserId));

    return Result.fromValue(dataset.id());
  } catch (ConnectDatasetFailure failure) {
    return Result.fromError(failure.error());
  }
}

private void validateConnectRequest(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    String connectedByUserId) {

  Objects.requireNonNull(projectId, "projectId must not be null");
  Objects.requireNonNull(sourceType, "sourceType must not be null");
  Objects.requireNonNull(
      externalHandleValue, "externalHandleValue must not be null");
  Objects.requireNonNull(
      connectedByUserId, "connectedByUserId must not be null");
}

private InstanceConfig resolveDatasetInstance(String instanceId) {
  try {
    return resolveInstanceConfig(instanceId);
  } catch (DatasetSourceNotFoundException exception) {
    log.error("Instance not found: %s".formatted(instanceId));
    throw new ConnectDatasetFailure(
        ConnectDatasetError.INSTANCE_NOT_FOUND, exception);
  }
}

private ResourceMetadata resolveDatasetMetadata(
    String externalHandleValue,
    InstanceConfig config,
    String instanceId,
    String connectedByUserId) {

  Optional<ResourceMetadata> metadata;

  try {
    metadata = datasetSource.resolveMetadata(
        externalHandleValue, config, connectedByUserId);
  } catch (DatasetResolveException exception) {
    log.error(
        "Failed to resolve metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        exception);
    throw new ConnectDatasetFailure(
        ConnectDatasetError.CONNECT_FAILED, exception);
  } catch (Exception exception) {
    log.error(
        "Unexpected error resolving metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        exception);
    throw new ConnectDatasetFailure(
        ConnectDatasetError.RECORD_NOT_FOUND, exception);
  }

  if (metadata.isEmpty()) {
    log.warn(
        "Record %s not found on instance %s"
            .formatted(externalHandleValue, instanceId));
    throw new ConnectDatasetFailure(
        ConnectDatasetError.RECORD_NOT_FOUND);
  }

  return metadata.get();
}

private void verifyDatasetIsNotConnected(
    ProjectId projectId,
    ResourceMetadata metadata) {

  boolean alreadyConnected;

  try {
    alreadyConnected =
        associatedDatasetRepository.isActiveConnectionPresent(
            projectId, metadata.pid());
  } catch (Exception exception) {
    log.error(
        "Duplicate-check query failed for project %s / PID %s"
            .formatted(projectId, metadata.pid()),
        exception);
    throw new ConnectDatasetFailure(
        ConnectDatasetError.CONNECT_FAILED, exception);
  }

  if (alreadyConnected) {
    log.info(
        "Dataset with PID %s is already connected to project %s — skipping"
            .formatted(metadata.pid(), projectId));
    throw new ConnectDatasetFailure(
        ConnectDatasetError.ALREADY_CONNECTED);
  }
}

private List<DomainEvent> prepareDomainEventCollection() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher =
      LocalDomainEventDispatcher.instance();

  dispatcher.reset();
  dispatcher.subscribe(
      new ConnectedEventCollectorSubscriber(domainEvents));

  return domainEvents;
}

private AssociatedDataset createAssociatedDataset(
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
  } catch (Exception exception) {
    log.error(
        "Failed to create associated dataset aggregate", exception);
    throw new ConnectDatasetFailure(
        ConnectDatasetError.CONNECT_FAILED, exception);
  }
}

private void saveAssociatedDataset(
    AssociatedDataset dataset,
    ProjectId projectId) {

  try {
    associatedDatasetRepository.save(dataset);
  } catch (Exception exception) {
    log.error(
        "Failed to persist associated dataset for project %s"
            .formatted(projectId),
        exception);
    throw new ConnectDatasetFailure(
        ConnectDatasetError.CONNECT_FAILED, exception);
  }
}

private void forwardDomainEvents(
    List<DomainEvent> domainEvents,
    ProjectId projectId) {

  try {
    DomainEventDispatcher dispatcher =
        DomainEventDispatcher.instance();

    for (DomainEvent domainEvent : domainEvents) {
      dispatcher.dispatch(domainEvent);
    }
  } catch (Exception exception) {
    log.warn(
        ("Event dispatch failed while forwarding domain event after dataset "
            + "connection on project %s; the connection itself succeeded, "
            + "but collaborators may not have been notified: %s")
            .formatted(projectId, exception.getMessage()));
  }
}

private static final class ConnectDatasetFailure
    extends RuntimeException {

  private final ConnectDatasetError error;

  private ConnectDatasetFailure(ConnectDatasetError error) {
    super(String.valueOf(error));
    this.error = error;
  }

  private ConnectDatasetFailure(
      ConnectDatasetError error,
      Throwable cause) {

    super(String.valueOf(error), cause);
    this.error = error;
  }

  private ConnectDatasetError error() {
    return error;
  }
}