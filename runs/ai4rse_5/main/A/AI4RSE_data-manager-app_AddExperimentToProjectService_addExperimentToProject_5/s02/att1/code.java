public Result<ExperimentId, RuntimeException> addExperimentToProject(
    ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {

  requireNonNull(projectId, "project id must not be null during experiment creation");
  validateOntologyTerms(species, ErrorCode.NO_SPECIES_DEFINED);
  validateOntologyTerms(specimens, ErrorCode.NO_SPECIMEN_DEFINED);
  validateOntologyTerms(analytes, ErrorCode.NO_ANALYTE_DEFINED);

  String resolvedExperimentName = resolveExperimentName(experimentName);

  return projectRepository.find(projectId)
      .map(project -> createExperiment(
          project,
          resolvedExperimentName,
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

  List<DomainEvent> domainEvents = captureExperimentCreatedEvents();

  return Result.<Experiment, RuntimeException>fromValue(
          Experiment.create(experimentName))
      .onValue(experiment -> experiment.addAnalytes(analytes))
      .onValue(experiment -> experiment.addSpecies(species))
      .onValue(experiment -> experiment.addSpecimens(specimens))
      .onValue(experiment -> saveExperiment(project, experiment))
      .map(Experiment::experimentId)
      .onValue(experimentId -> dispatch(domainEvents));
}

private List<DomainEvent> captureExperimentCreatedEvents() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();

  dispatcher.reset();
  dispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEvents));

  return domainEvents;
}

private void saveExperiment(Project project, Experiment experiment) {
  project.addExperiment(experiment);
  projectRepository.update(project);
}

private void dispatch(List<DomainEvent> domainEvents) {
  DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
  domainEvents.forEach(dispatcher::dispatch);
}

private void validateOntologyTerms(
    List<OntologyTerm> ontologyTerms,
    ErrorCode errorCode) {

  if (CollectionUtils.isEmpty(ontologyTerms)) {
    throw new ApplicationException(
        errorCode,
        ErrorParameters.of(ontologyTerms));
  }
}

private String resolveExperimentName(String experimentName) {
  return experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
}