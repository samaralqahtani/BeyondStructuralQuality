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

  Optional<Project> project = projectRepository.find(projectId);
  if (project.isEmpty()) {
    return Result.fromError(new ProjectNotFoundException());
  }

  List<DomainEvent> domainEvents = prepareDomainEventCapture();

  return createExperiment(normalizeName(experimentName), species, specimens, analytes)
      .onValue(experiment -> addToProject(project.get(), experiment))
      .map(Experiment::experimentId)
      .onValue(ignored -> dispatch(domainEvents));
}

private static String normalizeName(String experimentName) {
  return experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
}

private static void validateTerms(List<OntologyTerm> terms, ErrorCode errorCode) {
  if (CollectionUtils.isEmpty(terms)) {
    throw new ApplicationException(errorCode, ErrorParameters.of(terms));
  }
}

private static List<DomainEvent> prepareDomainEventCapture() {
  List<DomainEvent> domainEvents = new ArrayList<>();
  LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();
  dispatcher.reset();
  dispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEvents));
  return domainEvents;
}

private static Result<Experiment, RuntimeException> createExperiment(
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {

  return Result.<Experiment, RuntimeException>fromValue(Experiment.create(experimentName))
      .onValue(experiment -> experiment.addAnalytes(analytes))
      .onValue(experiment -> experiment.addSpecies(species))
      .onValue(experiment -> experiment.addSpecimens(specimens));
}

private void addToProject(Project project, Experiment experiment) {
  project.addExperiment(experiment);
  projectRepository.update(project);
}

private static void dispatch(List<DomainEvent> domainEvents) {
  DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
  domainEvents.forEach(dispatcher::dispatch);
}