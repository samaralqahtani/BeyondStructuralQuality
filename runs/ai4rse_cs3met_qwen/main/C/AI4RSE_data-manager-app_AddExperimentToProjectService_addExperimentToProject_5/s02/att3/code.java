public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  requireNonNull(projectId, "project id must not be null during experiment creation");
  
  experimentName = sanitizeExperimentName(experimentName);
  validateRequiredParameters(species, specimens, analytes);
  
  return projectRepository.find(projectId)
      .map(project -> createExperimentInProject(project, experimentName, species, specimens, analytes))
      .orElseGet(() -> Result.fromError(new ProjectNotFoundException()));
}

private String sanitizeExperimentName(String experimentName) {
  return experimentName == null || experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
}

private void validateRequiredParameters(List<OntologyTerm> species, List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  if (CollectionUtils.isEmpty(species)) {
    throw new ApplicationException(ErrorCode.NO_SPECIES_DEFINED, ErrorParameters.of(species));
  }
  if (CollectionUtils.isEmpty(specimens)) {
    throw new ApplicationException(ErrorCode.NO_SPECIMEN_DEFINED, ErrorParameters.of(specimens));
  }
  if (CollectionUtils.isEmpty(analytes)) {
    throw new ApplicationException(ErrorCode.NO_ANALYTE_DEFINED, ErrorParameters.of(analytes));
  }
}

private Result<ExperimentId, RuntimeException> createExperimentInProject(Project project,
    String experimentName, List<OntologyTerm> species, List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  
  ExperimentEventContext eventContext = setupEventContext();
  
  try {
    return Result.<Experiment, RuntimeException>fromValue(Experiment.create(experimentName))
        .onValue(exp -> exp.addAnalytes(analytes))
        .onValue(exp -> exp.addSpecies(species))
        .onValue(exp -> exp.addSpecimens(specimens))
        .onValue(experiment -> persistExperiment(project, experiment))
        .map(Experiment::experimentId)
        .onValue(experimentId -> dispatchEvents(eventContext.domainEventsCache));
  } catch (Exception e) {
    return Result.fromError(e);
  }
}

private ExperimentEventContext setupEventContext() {
  List<DomainEvent> domainEventsCache = new ArrayList<>();
  var localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
  localDomainEventDispatcher.reset();
  localDomainEventDispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEventsCache));
  return new ExperimentEventContext(domainEventsCache);
}

private void persistExperiment(Project project, Experiment experiment) {
  project.addExperiment(experiment);
  projectRepository.update(project);
}

private void dispatchEvents(List<DomainEvent> domainEventsCache) {
  domainEventsCache.forEach(domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
}

private record ExperimentEventContext(List<DomainEvent> domainEventsCache) {}