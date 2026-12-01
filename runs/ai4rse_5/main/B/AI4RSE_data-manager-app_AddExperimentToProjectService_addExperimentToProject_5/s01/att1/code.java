public Result<ExperimentId, RuntimeException> addExperimentToProject(
    ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  requireNonNull(projectId, "project id must not be null during experiment creation");

  validateTerms(species, ErrorCode.NO_SPECIES_DEFINED);
  validateTerms(specimens, ErrorCode.NO_SPECIMEN_DEFINED);
  validateTerms(analytes, ErrorCode.NO_ANALYTE_DEFINED);

  String normalizedExperimentName = normalizeExperimentName(experimentName);

  return projectRepository.find(projectId)
      .map(project -> createExperiment(
          project,
          normalizedExperimentName,
          species,
          specimens,
          analytes))
      .orElseGet(() -> Result.fromError(new ProjectNotFoundException()));
}

private Result<ExperimentId, RuntimeException> createExperiment(
    Project project,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  List<DomainEvent> domainEvents = subscribeToExperimentCreatedEvents();

  return Result.<Experiment, RuntimeException>fromValue(Experiment.create(experimentName))
      .onValue(experiment -> experiment.addAnalytes(analytes))
      .onValue(experiment -> experiment.addSpecies(species))
      .onValue(experiment -> experiment.addSpecimens(specimens))
      .onValue(experiment -> addExperimentToProject(project, experiment))
      .map(Experiment::experimentId)
      .onValue(experimentId -> dispatch(domainEvents));
}

private void addExperimentToProject(Project project, Experiment experiment) {
  project.addExperiment(experiment);
  projectRepository.update(project);
}

private List<DomainEvent> subscribeToExperimentCreatedEvents() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();
  dispatcher.reset();
  dispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEvents));
  return domainEvents;
}

private void dispatch(List<DomainEvent> domainEvents) {
  DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
  domainEvents.forEach(dispatcher::dispatch);
}

private void validateTerms(List<OntologyTerm> terms, ErrorCode errorCode) {
  if (CollectionUtils.isEmpty(terms)) {
    throw new ApplicationException(errorCode, ErrorParameters.of(terms));
  }
}

private String normalizeExperimentName(String experimentName) {
  return experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
}