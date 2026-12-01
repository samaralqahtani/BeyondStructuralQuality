public Result<AssociatedDatasetId, ConnectDatasetError> connectDataset(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) {

  validateConnectDatasetArguments(
      projectId, sourceType, externalHandleValue, connectedByUserId);

  ConnectStep<InstanceConfig> configStep = resolveConfig(instanceId);
  if (configStep.failed()) {
    return Result.fromError(configStep.error());
  }

  ConnectStep<ResourceMetadata> metadataStep =
      resolveMetadata(
          externalHandleValue,
          configStep.value(),
          instanceId,
          connectedByUserId);
  if (metadataStep.failed()) {
    return Result.fromError(metadataStep.error());
  }

  ResourceMetadata metadata = metadataStep.value();
  ConnectDatasetError duplicateError =
      checkForExistingConnection(projectId, metadata);
  if (duplicateError != null) {
    return Result.fromError(duplicateError);
  }

  List<DomainEvent> domainEvents = configureEventCollection();

  ConnectStep<AssociatedDataset> datasetStep =
      createDataset(
          projectId,
          sourceType,
          externalHandleValue,
          metadata,
          connectedByUserId,
          experimentId);
  if (datasetStep.failed()) {
    return Result.fromError(datasetStep.error());
  }

  AssociatedDataset dataset = datasetStep.value();
  ConnectDatasetError persistenceError = persistDataset(dataset, projectId);
  if (persistenceError != null) {
    return Result.fromError(persistenceError);
  }

  forwardDomainEvents(domainEvents, projectId);

  log.info(
      "Dataset %s connected to project %s by user %s"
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
  Objects.requireNonNull(
      externalHandleValue, "externalHandleValue must not be null");
  Objects.requireNonNull(
      connectedByUserId, "connectedByUserId must not be null");
}

private ConnectStep<InstanceConfig> resolveConfig(String instanceId) {
  try {
    return ConnectStep.success(resolveInstanceConfig(instanceId));
  } catch (DatasetSourceNotFoundException exception) {
    log.error("Instance not found: %s".formatted(instanceId));
    return ConnectStep.failure(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private ConnectStep<ResourceMetadata> resolveMetadata(
    String externalHandleValue,
    InstanceConfig config,
    String instanceId,
    String connectedByUserId) {

  try {
    Optional<ResourceMetadata> metadata =
        datasetSource.resolveMetadata(
            externalHandleValue, config, connectedByUserId);

    if (metadata.isEmpty()) {
      log.warn(
          "Record %s not found on instance %s"
              .formatted(externalHandleValue, instanceId));
      return ConnectStep.failure(ConnectDatasetError.RECORD_NOT_FOUND);
    }

    return ConnectStep.success(metadata.get());
  } catch (DatasetResolveException exception) {
    log.error(
        "Failed to resolve metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        exception);
    return ConnectStep.failure(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception exception) {
    log.error(
        "Unexpected error resolving metadata for record %s on instance %s"
            .formatted(externalHandleValue, instanceId),
        exception);
    return ConnectStep.failure(ConnectDatasetError.RECORD_NOT_FOUND);
  }
}

@Nullable
private ConnectDatasetError checkForExistingConnection(
    ProjectId projectId,
    ResourceMetadata metadata) {

  try {
    boolean alreadyConnected =
        associatedDatasetRepository.isActiveConnectionPresent(
            projectId, metadata.pid());

    if (!alreadyConnected) {
      return null;
    }

    log.info(
        "Dataset with PID %s is already connected to project %s - skipping"
            .formatted(metadata.pid(), projectId));
    return ConnectDatasetError.ALREADY_CONNECTED;
  } catch (Exception exception) {
    log.error(
        "Duplicate-check query failed for project %s / PID %s"
            .formatted(projectId, metadata.pid()),
        exception);
    return ConnectDatasetError.CONNECT_FAILED;
  }
}

private List<DomainEvent> configureEventCollection() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher =
      LocalDomainEventDispatcher.instance();

  dispatcher.reset();
  dispatcher.subscribe(
      new ConnectedEventCollectorSubscriber(domainEvents));

  return domainEvents;
}

private ConnectStep<AssociatedDataset> createDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {

  try {
    AssociatedDataset dataset =
        AssociatedDataset.connect(
            projectId,
            sourceType,
            new ExternalHandle(externalHandleValue),
            metadata,
            connectedByUserId,
            experimentId);

    return ConnectStep.success(dataset);
  } catch (Exception exception) {
    log.error(
        "Failed to create associated dataset aggregate", exception);
    return ConnectStep.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

@Nullable
private ConnectDatasetError persistDataset(
    AssociatedDataset dataset,
    ProjectId projectId) {

  try {
    associatedDatasetRepository.save(dataset);
    return null;
  } catch (Exception exception) {
    log.error(
        "Failed to persist associated dataset for project %s"
            .formatted(projectId),
        exception);
    return ConnectDatasetError.CONNECT_FAILED;
  }
}

private void forwardDomainEvents(
    List<DomainEvent> domainEvents,
    ProjectId projectId) {

  try {
    DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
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

private static final class ConnectStep<T> {

  private final T value;
  private final ConnectDatasetError error;

  private ConnectStep(T value, ConnectDatasetError error) {
    this.value = value;
    this.error = error;
  }

  private static <T> ConnectStep<T> success(T value) {
    return new ConnectStep<>(value, null);
  }

  private static <T> ConnectStep<T> failure(
      ConnectDatasetError error) {
    return new ConnectStep<>(null, error);
  }

  private boolean failed() {
    return error != null;
  }

  private T value() {
    return value;
  }

  private ConnectDatasetError error() {
    return error;
  }
}