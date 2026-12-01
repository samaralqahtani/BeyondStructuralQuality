public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  requireNonNull(projectId, "project id must not be null during experiment creation");
  
  experimentName = validateAndSetDefaultName(experimentName);
  
  validateInputLists(species, specimens, analytes);
  
  return projectRepository.find(projectId)
      .map(project -> createAndAddExperiment(project, experimentName, species, specimens, analytes))
      .orElseGet(() -> Result.fromError(new ProjectNotFoundException()));
}

private String validateAndSetDefaultName(String experimentName) {
  return experimentName == null || experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
}

private void validateInputLists(List<OntologyTerm> species, List<OntologyTerm> specimens, List<OntologyTerm> analytes) {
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

private Result<ExperimentId, RuntimeException> createAndAddExperiment(Project project, 
    String experimentName, 
    List<OntologyTerm> species, 
    List<OntologyTerm> specimens, 
    List<OntologyTerm> analytes) {
  
  List<DomainEvent> domainEventsCache = new ArrayList<>();
  var localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
  localDomainEventDispatcher.reset();
  localDomainEventDispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEventsCache));
  
  Result<ExperimentId, RuntimeException> result = Result.<Experiment, RuntimeException>fromValue(Experiment.create(experimentName))
      .onValue(exp -> exp.addAnalytes(analytes))
      .onValue(exp -> exp.addSpecies(species))
      .onValue(exp -> exp.addSpecimens(specimens))
      .onValue(experiment -> {
        project.addExperiment(experiment);
        projectRepository.update(project);
      })
      .map(Experiment::experimentId);
      
  // Dispatch events after experiment creation
  result.onValue(experimentId -> dispatchEvents(domainEventsCache));
  
  return result;
}

private void dispatchEvents(List<DomainEvent> domainEventsCache) {
  domainEventsCache.forEach(domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
}