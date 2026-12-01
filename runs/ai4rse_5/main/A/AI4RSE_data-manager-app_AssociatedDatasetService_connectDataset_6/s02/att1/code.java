public Result<AssociatedDatasetId, ConnectDatasetError> connectDataset(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) {

  validateConnectRequest(projectId, sourceType, externalHandleValue, connectedByUserId);

  StepResult<InstanceConfig> configResult = resolveConfig(instanceId);
  if (configResult.failed()) {
    return Result.fromError(configResult.error());
  }

  StepResult<ResourceMetadata> metadataResult = resolveMetadata(
      externalHandleValue,
      instanceId,
      configResult.value(),
      connectedByUserId);
  if (metadataResult.failed()) {
    return Result.fromError(metadataResult.error());
  }

  ResourceMetadata metadata = metadataResult.value();
  ConnectDatasetError duplicateCheckError = checkForDuplicate(projectId, metadata);
  if (duplicateCheckError != null) {
    return Result.fromError(duplicateCheckError);
  }

  List<DomainEvent> domainEvents = prepareDomainEventCollection();

  StepResult<AssociatedDataset> datasetResult = createDataset(
      projectId,
      sourceType,
      externalHandleValue,
      metadata,
      connectedByUserId,
      experimentId);
  if (datasetResult.failed()) {
    return Result.fromError(datasetResult.error());
  }

  AssociatedDataset dataset = datasetResult.value();
  if (!persistDataset(dataset, projectId)) {
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }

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

private StepResult<InstanceConfig> resolveConfig(String instanceId) {
  try {
    return StepResult.success(resolveInstanceConfig(instanceId));
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    return StepResult.failure(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private StepResult<ResourceMetadata> resolveMetadata(
    String externalHandleValue,
    String instanceId,
    InstanceConfig config,
    String connectedByUserId) {

  try {
    Optional<ResourceMetadata> metadata =
        datasetSource.resolveMetadata(externalHandleValue, config, connectedByUserId);

    if (metadata.isEmpty()) {
      log.warn("Record %s not found on instance %s"
          .formatted(externalHandleValue, instanceId));
      return StepResult.failure(ConnectDatasetError.RECORD_NOT_FOUND);
    }

    return StepResult.success(metadata.get());
  } catch (DatasetResolveException e) {
    log.error("Failed to resolve metadata for record %s on instance %s"
        .formatted(externalHandleValue, instanceId), e);
    return StepResult.failure(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception e) {
    log.error("Unexpected error resolving metadata for record %s on instance %s"
        .formatted(externalHandleValue, instanceId), e);
    return StepResult.failure(ConnectDatasetError.RECORD_NOT_FOUND);
  }
}

@Nullable
private ConnectDatasetError checkForDuplicate(
    ProjectId projectId,
    ResourceMetadata metadata) {

  try {
    if (!associatedDatasetRepository.isActiveConnectionPresent(projectId, metadata.pid())) {
      return null;
    }

    log.info("Dataset with PID %s is already connected to project %s — skipping"
        .formatted(metadata.pid(), projectId));
    return ConnectDatasetError.ALREADY_CONNECTED;
  } catch (Exception e) {
    log.error("Duplicate-check query failed for project %s / PID %s"
        .formatted(projectId, metadata.pid()), e);
    return ConnectDatasetError.CONNECT_FAILED;
  }
}

private List<DomainEvent> prepareDomainEventCollection() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();

  dispatcher.reset();
  dispatcher.subscribe(new ConnectedEventCollectorSubscriber(domainEvents));

  return domainEvents;
}

private StepResult<AssociatedDataset> createDataset(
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

    return StepResult.success(dataset);
  } catch (Exception e) {
    log.error("Failed to create associated dataset aggregate", e);
    return StepResult.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private boolean persistDataset(AssociatedDataset dataset, ProjectId projectId) {
  try {
    associatedDatasetRepository.save(dataset);
    return true;
  } catch (Exception e) {
    log.error("Failed to persist associated dataset for project %s"
        .formatted(projectId), e);
    return false;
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
        ("Event dispatch failed after dataset connection on project %s; "
            + "the connection itself succeeded, but collaborators may not "
            + "have been notified: %s")
            .formatted(projectId, e.getMessage()));
  }
}

private record StepResult<T>(
    @Nullable T value,
    @Nullable ConnectDatasetError error) {

  private static <T> StepResult<T> success(T value) {
    return new StepResult<>(Objects.requireNonNull(value), null);
  }

  private static <T> StepResult<T> failure(ConnectDatasetError error) {
    return new StepResult<>(null, Objects.requireNonNull(error));
  }

  private boolean failed() {
    return error != null;
  }
}