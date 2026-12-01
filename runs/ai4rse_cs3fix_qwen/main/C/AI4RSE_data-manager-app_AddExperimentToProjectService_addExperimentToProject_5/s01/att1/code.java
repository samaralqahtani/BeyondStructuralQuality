public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  requireNonNull(projectId, "project id must not be null during experiment creation");
  
  String validatedExperimentName = validateExperimentName(experimentName);
  validateOntologyTerms(species, specimens, analytes);
  
  return findProject(projectId)
      .flatMap(project -> createAndAddExperiment(project, validatedExperimentName, species, specimens, analytes))
      .onValue(this::dispatchDomainEvents);
}

private String validateExperimentName(String experimentName) {
  return experimentName == null || experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
}

private void validateOntologyTerms(List<OntologyTerm> species, List<OntologyTerm> specimens, List<OntologyTerm> analytes) {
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

private Result<Project, RuntimeException> findProject(ProjectId projectId) {
  Optional<Project> optionalProject = projectRepository.find(projectId);
  return optionalProject.map(Result::<Project, RuntimeException>fromValue)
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
      .onValue(experimentId -> this.cachedDomainEvents = domainEventsCache);
}

private void dispatchDomainEvents(ExperimentId experimentId) {
  if (cachedDomainEvents != null) {
    cachedDomainEvents.forEach(domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
    cachedDomainEvents = null;
  }
}

private List<DomainEvent> cachedDomainEvents;