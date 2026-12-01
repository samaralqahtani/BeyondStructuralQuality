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

  // Step 1: Resolve instance configuration
  InstanceConfig config = resolveConfig(instanceId);
  if (config == null) {
    return Result.fromError(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }

  // Step 2: Resolve resource metadata
  ResourceMetadata metadata = resolveMetadata(externalHandleValue, config, connectedByUserId);
  if (metadata == null) {
    return Result.fromError(ConnectDatasetError.RECORD_NOT_FOUND);
  }

  // Step 3: Check for duplicates
  if (isAlreadyConnected(projectId, metadata.pid())) {
    return Result.fromError(ConnectDatasetError.ALREADY_CONNECTED);
  }

  // Step 4: Create and persist dataset
  return createAndPersistDataset(
      projectId, sourceType, externalHandleValue, experimentId, 
      connectedByUserId, metadata);
}

private InstanceConfig resolveConfig(String instanceId) {
  try {
    return resolveInstanceConfig(instanceId);
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    return null;
  }
}

private ResourceMetadata resolveMetadata(String externalHandleValue, 
                                       InstanceConfig config, 
                                       String connectedByUserId) {
  try {
    Optional<ResourceMetadata> metadata = datasetSource.resolveMetadata(
        externalHandleValue, config, connectedByUserId);
    if (metadata.isEmpty()) {
      log.warn("Record %s not found on instance %s".formatted(externalHandleValue, config.id()));
      return null;
    }
    return metadata.get();
  } catch (DatasetResolveException e) {
    log.error("Failed to resolve metadata for record %s on instance %s"
        .formatted(externalHandleValue, config.id()), e);
    return null;
  } catch (Exception e) {
    log.error("Unexpected error resolving metadata for record %s on instance %s"
        .formatted(externalHandleValue, config.id()), e);
    return null;
  }
}

private boolean isAlreadyConnected(ProjectId projectId, String pid) {
  try {
    boolean alreadyConnected = associatedDatasetRepository.isActiveConnectionPresent(projectId, pid);
    if (alreadyConnected) {
      log.info("Dataset with PID %s is already connected to project %s — skipping"
          .formatted(pid, projectId));
    }
    return alreadyConnected;
  } catch (Exception e) {
    log.error("Duplicate-check query failed for project %s / PID %s"
        .formatted(projectId, pid), e);
    return false; // Treat failure as not duplicate to avoid blocking legitimate connections
  }
}

private Result<AssociatedDatasetId, ConnectDatasetError> createAndPersistDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId,
    ResourceMetadata metadata) {

  List<DomainEvent> domainEventsCache = new ArrayList<>();
  var localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
  localDomainEventDispatcher.reset();
  localDomainEventDispatcher.subscribe(new ConnectedEventCollectorSubscriber(domainEventsCache));

  AssociatedDataset dataset;
  try {
    dataset = AssociatedDataset.connect(
        projectId,
        sourceType,
        new ExternalHandle(externalHandleValue),
        metadata,
        connectedByUserId,
        experimentId);
  } catch (Exception e) {
    log.error("Failed to create associated dataset aggregate", e);
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }

  try {
    associatedDatasetRepository.save(dataset);
  } catch (Exception e) {
    log.error("Failed to persist associated dataset for project %s".formatted(projectId), e);
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }

  dispatchEvents(domainEventsCache, projectId);
  
  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return Result.fromValue(dataset.id());
}

private void dispatchEvents(List<DomainEvent> domainEventsCache, ProjectId projectId) {
  try {
    domainEventsCache.forEach(
        domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
  } catch (Exception e) {
    log.warn("Event dispatch failed while forwarding domain event "
        + "after dataset connection on project %s; the connection ".formatted(projectId)
        + "itself succeeded, but collaborators may not have been "
        + "notified: %s".formatted(e.getMessage()));
  }
}