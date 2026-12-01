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

  return resolveInstanceConfig(instanceId)
      .flatMap(config -> processDatasetConnection(
          projectId, sourceType, instanceId, externalHandleValue, 
          experimentId, connectedByUserId, config));
}

private Result<InstanceConfig, ConnectDatasetError> resolveInstanceConfig(String instanceId) {
  try {
    return Result.fromValue(this.resolveInstanceConfig(instanceId));
  } catch (DatasetSourceNotFoundException e) {
    log.error("Instance not found: %s".formatted(instanceId));
    return Result.fromError(ConnectDatasetError.INSTANCE_NOT_FOUND);
  }
}

private Result<ResourceMetadata, ConnectDatasetError> resolveMetadata(
    String externalHandleValue, String instanceId, 
    InstanceConfig config, String connectedByUserId) {
  try {
    Optional<ResourceMetadata> metadata = datasetSource.resolveMetadata(
        externalHandleValue, config, connectedByUserId);
    
    if (metadata.isEmpty()) {
      log.warn("Record %s not found on instance %s".formatted(externalHandleValue, instanceId));
      return Result.fromError(ConnectDatasetError.RECORD_NOT_FOUND);
    }
    
    return Result.fromValue(metadata.get());
  } catch (DatasetResolveException e) {
    log.error("Failed to resolve metadata for record %s on instance %s"
        .formatted(externalHandleValue, instanceId), e);
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  } catch (Exception e) {
    log.error("Unexpected error resolving metadata for record %s on instance %s"
        .formatted(externalHandleValue, instanceId), e);
    return Result.fromError(ConnectDatasetError.RECORD_NOT_FOUND);
  }
}

private Result<Void, ConnectDatasetError> checkDuplicateConnection(
    ProjectId projectId, String pid, String instanceId) {
  try {
    boolean alreadyConnected = associatedDatasetRepository.isActiveConnectionPresent(projectId, pid);
    if (alreadyConnected) {
      log.info("Dataset with PID %s is already connected to project %s — skipping"
          .formatted(pid, projectId));
      return Result.fromError(ConnectDatasetError.ALREADY_CONNECTED);
    }
    return Result.fromValue(null);
  } catch (Exception e) {
    log.error("Duplicate-check query failed for project %s / PID %s"
        .formatted(projectId, pid), e);
    return Result.fromError(ConnectDatasetError.CONNECT_FAILED);
  }
}

private Result<AssociatedDatasetId, ConnectDatasetError> createAndPersistDataset(
    ProjectId projectId,
    SourceType sourceType,
    String externalHandleValue,
    ResourceMetadata metadata,
    String connectedByUserId,
    @Nullable ExperimentId experimentId) {
  
  // Set up local event dispatcher to cache events emitted during the aggregate creation
  List<DomainEvent> domainEventsCache = new ArrayList<>();
  var localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
  localDomainEventDispatcher.reset();
  localDomainEventDispatcher.subscribe(
      new ConnectedEventCollectorSubscriber(domainEventsCache));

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

  // Forward cached events to the global domain event dispatcher
  try {
    domainEventsCache.forEach(
        domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
  } catch (Exception e) {
    log.warn("Event dispatch failed while forwarding domain event "
        + "after dataset connection on project %s; the connection ".formatted(projectId)
        + "itself succeeded, but collaborators may not have been "
        + "notified: %s".formatted(e.getMessage()));
  }

  log.info("Dataset %s connected to project %s by user %s"
      .formatted(dataset.id(), projectId, connectedByUserId));

  return Result.fromValue(dataset.id());
}

private Result<AssociatedDatasetId, ConnectDatasetError> processDatasetConnection(
    ProjectId projectId,
    SourceType sourceType,
    String instanceId,
    String externalHandleValue,
    @Nullable ExperimentId experimentId,
    String connectedByUserId,
    InstanceConfig config) {
      
  return resolveMetadata(externalHandleValue, instanceId, config, connectedByUserId)
      .flatMap(metadata -> checkDuplicateConnection(projectId, metadata.pid(), instanceId)
          .mapEmpty(() -> metadata))
      .flatMap(metadata -> createAndPersistDataset(
          projectId, sourceType, externalHandleValue, metadata, 
          connectedByUserId, experimentId));
}