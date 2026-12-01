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
  InstanceConfig config = resolveInstanceConfigSafely(instanceId);
  if (config == null) {
    return Result.fromError(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }

  // Step 2: Resolve resource metadata
  Optional<ResourceMetadata> metadata = resolveResourceMetadata(
      externalHandleValue, config, connectedByUserId);
  if (metadata.isEmpty()) {
    return Result.fromError(ConnectDatasetError.RECORD_NOT_FOUND);
  }

  // Step 3: Check for duplicate connections
  Result<Boolean, ConnectDatasetError> duplicateCheckResult = 
      checkForDuplicateConnection(projectId, metadata.get().pid());
  if (duplicateCheckResult.isError()) {
    return Result.fromError(duplicateCheckResult.getError().get());
  }
  if (duplicateCheckResult.getValue().orElse(false)) {
    log.info("Dataset with PID %s is already connected to project %s — skipping"
        .formatted(metadata.get().pid(), projectId));
    return Result.fromError(ConnectDatasetError.ALREADY_CONNECTED);
  }

  // Step 4: Set up local event dispatcher
  List<DomainEvent> domainEventsCache = new ArrayList<>();
  var localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
  localDomainEventDispatcher.reset();
  localDomainEventDispatcher.subscribe(
      new ConnectedEventCollectorSubscriber(domainEventsCache));

  // Step 5: Create the aggregate
  AssociatedDataset dataset = createAssociatedDataset(
      projectId, sourceType, externalHandleValue, metadata.get(), 
      connectedByUserId, experimentId);
  if (dataset == null) {
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }

  // Step 6: Persist the dataset
  if (!persistDataset(dataset)) {
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }

  // Step 7: Dispatch events
  dispatchCachedEvents(domainEventsCache, projectId);

  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return Result.fromValue(dataset.id());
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
        .formatted(externalHandleValue, config.getId()), e);
    return Optional.empty();
  } catch (Exception e) {
    log.error("Unexpected error resolving metadata for record %s on instance %s"
        .formatted(externalHandleValue, config.getId()), e);
    return Optional.empty();
  }
}

private Result<Boolean, ConnectDatasetError> checkForDuplicateConnection(
    ProjectId projectId, String pid) {
  
  try {
    boolean alreadyConnected = associatedDatasetRepository.isActiveConnectionPresent(projectId, pid);
    return Result.fromValue(alreadyConnected);
  } catch (Exception e) {
    log.error("Duplicate-check query failed for project %s / PID %s"
        .formatted(projectId, pid), e);
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }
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
  } catch (Exception e) {
    log.error("Failed to create associated dataset aggregate", e);
    return null;
  }
}

private boolean persistDataset(AssociatedDataset dataset) {
  try {
    associatedDatasetRepository.save(dataset);
    return true;
  } catch (Exception e) {
    log.error("Failed to persist associated dataset for project %s".formatted(dataset.getProjectId()), e);
    return false;
  }
}

private void dispatchCachedEvents(List<DomainEvent> domainEventsCache, ProjectId projectId) {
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