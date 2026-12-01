public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  requireNonNull(projectId, "project id must not be null during experiment creation");
  
  validateExperimentInputs(experimentName, species, specimens, analytes);
  
  return findProject(projectId)
      .flatMap(project -> createAndAddExperiment(project, experimentName, species, specimens, analytes));
}

private void validateExperimentInputs(String experimentName, 
                                     List<OntologyTerm> species,
                                     List<OntologyTerm> specimens,
                                     List<OntologyTerm> analytes) {
  if (experimentName.isBlank()) {
    experimentName = "Unnamed Experiment";
  }
  
  validateRequiredTerms(species, ErrorCode.NO_SPECIES_DEFINED);
  validateRequiredTerms(specimens, ErrorCode.NO_SPECIMEN_DEFINED);
  validateRequiredTerms(analytes, ErrorCode.NO_ANALYTE_DEFINED);
}

private void validateRequiredTerms(List<OntologyTerm> terms, ErrorCode errorCode) {
  if (CollectionUtils.isEmpty(terms)) {
    throw new ApplicationException(errorCode, ErrorParameters.of(terms));
  }
}

private Result<Project, RuntimeException> findProject(ProjectId projectId) {
  return projectRepository.find(projectId)
      .map(Result::<Project, RuntimeException>fromValue)
      .orElseGet(() -> Result.fromError(new ProjectNotFoundException()));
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

  return Result.<Experiment, RuntimeException>fromValue(Experiment.create(experimentName))
      .onValue(exp -> exp.addAnalytes(analytes))
      .onValue(exp -> exp.addSpecies(species))
      .onValue(exp -> exp.addSpecimens(specimens))
      .onValue(experiment -> {
        project.addExperiment(experiment);
        projectRepository.update(project);
      })
      .map(Experiment::experimentId)
      .onValue(experimentId -> dispatchDomainEvents(domainEventsCache));
}

private void dispatchDomainEvents(List<DomainEvent> domainEventsCache) {
  domainEventsCache.forEach(domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
}