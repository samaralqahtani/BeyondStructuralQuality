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

  // Resolve instance configuration
  InstanceConfig config = resolveInstanceConfigSafely(instanceId);
  if (config == null) {
    return Result.fromError(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }

  // Resolve resource metadata
  Optional<ResourceMetadata> metadata = resolveResourceMetadata(
      externalHandleValue, config, connectedByUserId);
  if (metadata.isEmpty()) {
    return Result.fromError(ConnectDatasetError.RECORD_NOT_FOUND);
  }

  // Check for duplicate connection
  if (isAlreadyConnected(projectId, metadata.get().pid())) {
    return Result.fromError(ConnectDatasetError.ALREADY_CONNECTED);
  }

  // Create and persist dataset
  return createAndPersistDataset(
      projectId, sourceType, externalHandleValue, experimentId, 
      connectedByUserId, metadata.get());
}

private InstanceConfig resolveInstanceConfigSafely(String instanceId) {
  try {
    return resolveInstanceConfig(instanceId);
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    return null;
  }
}

private Optional<ResourceMetadata> resolveResourceMetadata(
    String externalHandleValue, InstanceConfig config, String userId) {
  
  try {
    return datasetSource.resolveMetadata(externalHandleValue, config, userId);
  } catch (DatasetResolveException e) {
    log.error("Failed to resolve metadata for record %s on instance %s"
        .formatted(externalHandleValue, config.id()), e);
    return Optional.empty();
  } catch (Exception e) {
    log.error("Unexpected error resolving metadata for record %s on instance %s"
        .formatted(externalHandleValue, config.id()), e);
    return Optional.empty();
  }
}

private boolean isAlreadyConnected(ProjectId projectId, String pid) {
  try {
    return associatedDatasetRepository.isActiveConnectionPresent(projectId, pid);
  } catch (Exception e) {
    log.error("Duplicate-check query failed for project %s / PID %s"
        .formatted(projectId, pid), e);
    // Treat persistence failure as connection failure
    throw new RuntimeException("Persistence error during duplicate check", e);
  }
}

private Result<AssociatedDatasetId, ConnectDatasetError> createAndPersistDataset(
    ProjectId projectId, SourceType sourceType, String externalHandleValue,
    ExperimentId experimentId, String connectedByUserId, ResourceMetadata metadata) {

  // Set up event collection
  List<DomainEvent> domainEventsCache = new ArrayList<>();
  var localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
  localDomainEventDispatcher.reset();
  localDomainEventDispatcher.subscribe(
      new ConnectedEventCollectorSubscriber(domainEventsCache));

  // Create and save dataset
  AssociatedDataset dataset;
  try {
    dataset = AssociatedDataset.connect(
        projectId, sourceType, new ExternalHandle(externalHandleValue),
        metadata, connectedByUserId, experimentId);
    associatedDatasetRepository.save(dataset);
  } catch (Exception e) {
    log.error("Failed to create or persist associated dataset for project %s".formatted(projectId), e);
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }

  // Dispatch events after successful persistence
  dispatchDomainEvents(domainEventsCache, projectId);

  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return Result.fromValue(dataset.id());
}

private void dispatchDomainEvents(List<DomainEvent> events, ProjectId projectId) {
  try {
    events.forEach(domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
  } catch (Exception e) {
    log.warn("Event dispatch failed while forwarding domain event "
        + "after dataset connection on project %s; the connection ".formatted(projectId)
        + "itself succeeded, but collaborators may not have been "
        + "notified: %s".formatted(e.getMessage()));
  }
}