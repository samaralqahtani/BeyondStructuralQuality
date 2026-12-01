public Result<AssociatedDatasetId, ConnectDatasetError> connectDataset(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId) {

  validateConnectionRequest(
      projectId, sourceType, externalHandleValue, connectedByUserId);

  var preparation = prepareConnection(
      projectId, instanceId, externalHandleValue, connectedByUserId);
  if (preparation.failed()) {
    return Result.fromError(preparation.error());
  }

  List<DomainEvent> domainEvents = configureLocalEventCollection();
  var creation = createAndPersistDataset(
      projectId,
      sourceType,
      externalHandleValue,
      preparation.value(),
      connectedByUserId,
      experimentId);

  if (creation.failed()) {
    return Result.fromError(creation.error());
  }

  AssociatedDataset dataset = creation.value();
  forwardDomainEvents(domainEvents, projectId);

  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return Result.fromValue(dataset.id());
}

private void validateConnectionRequest(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    String connectedByUserId) {

  Objects.requireNonNull(projectId, "projectId must not be null");
  Objects.requireNonNull(sourceType, "sourceType must not be null");
  Objects.requireNonNull(externalHandleValue, "externalHandleValue must not be null");
  Objects.requireNonNull(connectedByUserId, "connectedByUserId must not be null");
}

private ConnectionStep<ResourceMetadata> prepareConnection(
    ProjectId projectId,
    String instanceId,
    String externalHandleValue,
    String connectedByUserId) {

  var configResult = resolveConfig(instanceId);
  if (configResult.failed()) {
    return ConnectionStep.failure(configResult.error());
  }

  var metadataResult = resolveMetadata(
      externalHandleValue, instanceId, configResult.value(), connectedByUserId);
  if (metadataResult.failed()) {
    return metadataResult;
  }

  ResourceMetadata metadata = metadataResult.value();
  var duplicateCheck = checkForExistingConnection(projectId, metadata);
  if (duplicateCheck.failed()) {
    return ConnectionStep.failure(duplicateCheck.error());
  }

  return ConnectionStep.success(metadata);
}

private ConnectionStep<InstanceConfig> resolveConfig(String instanceId) {
  try {
    return ConnectionStep.success(resolveInstanceConfig(instanceId));
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    return ConnectionStep.failure(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private ConnectionStep<ResourceMetadata> resolveMetadata(
    String externalHandleValue,
    String instanceId,
    InstanceConfig config,
    String connectedByUserId) {

  try {
    return datasetSource.resolveMetadata(externalHandleValue, config, connectedByUserId)
        .map(ConnectionStep::success)
        .orElseGet(() -> {
          log.warn("Record %s not found on instance %s"
              .formatted(externalHandleValue, instanceId));
          return ConnectionStep.failure(ConnectDatasetError.RECORD_NOT_FOUND);
        });
  } catch (DatasetResolveException e) {
    log.error("Failed to resolve metadata for record %s on instance %s"
        .formatted(externalHandleValue, instanceId), e);
    return ConnectionStep.failure(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception e) {
    log.error("Unexpected error resolving metadata for record %s on instance %s"
        .formatted(externalHandleValue, instanceId), e);
    return ConnectionStep.failure(ConnectDatasetError.RECORD_NOT_FOUND);
  }
}

private ConnectionStep<Void> checkForExistingConnection(
    ProjectId projectId,
    ResourceMetadata metadata) {

  try {
    if (!associatedDatasetRepository.isActiveConnectionPresent(projectId, metadata.pid())) {
      return ConnectionStep.success(null);
    }

    log.info("Dataset with PID %s is already connected to project %s — skipping"
        .formatted(metadata.pid(), projectId));
    return ConnectionStep.failure(ConnectDatasetError.ALREADY_CONNECTED);
  } catch (Exception e) {
    log.error("Duplicate-check query failed for project %s / PID %s"
        .formatted(projectId, metadata.pid()), e);
    return ConnectionStep.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private List<DomainEvent> configureLocalEventCollection() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  var localDispatcher = LocalDomainEventDispatcher.instance();

  localDispatcher.reset();
  localDispatcher.subscribe(new ConnectedEventCollectorSubscriber(domainEvents));

  return domainEvents;
}

private ConnectionStep<AssociatedDataset> createAndPersistDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {

  var creation = createDataset(
      projectId,
      sourceType,
      externalHandleValue,
      metadata,
      connectedByUserId,
      experimentId);

  if (creation.failed()) {
    return creation;
  }

  return persistDataset(creation.value(), projectId);
}

private ConnectionStep<AssociatedDataset> createDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {

  try {
    return ConnectionStep.success(AssociatedDataset.connect(
        projectId,
        sourceType,
        new ExternalHandle(externalHandleValue),
        metadata,
        connectedByUserId,
        experimentId));
  } catch (Exception e) {
    log.error("Failed to create associated dataset aggregate", e);
    return ConnectionStep.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private ConnectionStep<AssociatedDataset> persistDataset(
    AssociatedDataset dataset,
    ProjectId projectId) {

  try {
    associatedDatasetRepository.save(dataset);
    return ConnectionStep.success(dataset);
  } catch (Exception e) {
    log.error("Failed to persist associated dataset for project %s".formatted(projectId), e);
    return ConnectionStep.failure(ConnectDatasetError.CONNECT_FAILED);
  }
}

private void forwardDomainEvents(
    List<DomainEvent> domainEvents,
    ProjectId projectId) {

  try {
    domainEvents.forEach(DomainEventDispatcher.instance()::dispatch);
  } catch (Exception e) {
    log.warn("Event dispatch failed while forwarding domain event "
        + "after dataset connection on project %s; the connection ".formatted(projectId)
        + "itself succeeded, but collaborators may not have been "
        + "notified: %s".formatted(e.getMessage()));
  }
}

private record ConnectionStep<T>(T value, ConnectDatasetError error) {

  private static <T> ConnectionStep<T> success(T value) {
    return new ConnectionStep<>(value, null);
  }

  private static <T> ConnectionStep<T> failure(ConnectDatasetError error) {
    return new ConnectionStep<>(null, Objects.requireNonNull(error));
  }

  private boolean failed() {
    return error != null;
  }
}