public Result<ExperimentId, RuntimeException> addExperimentToProject(
    ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {

  requireNonNull(projectId, "project id must not be null during experiment creation");
  validateOntologyTerms(species, specimens, analytes);

  Optional<Project> project = projectRepository.find(projectId);
  if (project.isEmpty()) {
    return Result.fromError(new ProjectNotFoundException());
  }

  List<DomainEvent> domainEvents = subscribeToExperimentCreatedEvents();

  return createExperiment(
          project.get(),
          normalizeExperimentName(experimentName),
          species,
          specimens,
          analytes)
      .map(Experiment::experimentId)
      .onValue(ignored -> dispatch(domainEvents));
}

private Result<Experiment, RuntimeException> createExperiment(
    Project project,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {

  return Result.<Experiment, RuntimeException>fromValue(Experiment.create(experimentName))
      .onValue(experiment -> experiment.addAnalytes(analytes))
      .onValue(experiment -> experiment.addSpecies(species))
      .onValue(experiment -> experiment.addSpecimens(specimens))
      .onValue(experiment -> addAndPersist(project, experiment));
}

private void addAndPersist(Project project, Experiment experiment) {
  project.addExperiment(experiment);
  projectRepository.update(project);
}

private void validateOntologyTerms(
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {

  requireTerms(species, ErrorCode.NO_SPECIES_DEFINED);
  requireTerms(specimens, ErrorCode.NO_SPECIMEN_DEFINED);
  requireTerms(analytes, ErrorCode.NO_ANALYTE_DEFINED);
}

private void requireTerms(List<OntologyTerm> terms, ErrorCode errorCode) {
  if (CollectionUtils.isEmpty(terms)) {
    throw new ApplicationException(errorCode, ErrorParameters.of(terms));
  }
}

private String normalizeExperimentName(String experimentName) {
  return experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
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