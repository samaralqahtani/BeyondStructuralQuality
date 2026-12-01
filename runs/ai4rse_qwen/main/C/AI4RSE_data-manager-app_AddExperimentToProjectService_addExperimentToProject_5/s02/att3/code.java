public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  requireNonNull(projectId, "project id must not be null during experiment creation");
  
  if (shouldUseDefaultName(experimentName)) {
    experimentName = "Unnamed Experiment";
  }
  
  try {
    validateOntologyTerms(species, specimens, analytes);
  } catch (ApplicationException e) {
    return Result.fromError(e);
  }
  
  return findProject(projectId)
      .flatMap(project -> createAndAddExperiment(project, experimentName, species, specimens, analytes));
}

private boolean shouldUseDefaultName(String experimentName) {
  return experimentName == null || experimentName.isBlank();
}

private void validateOntologyTerms(List<OntologyTerm> species, List<OntologyTerm> specimens,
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
  
  final List<DomainEvent> domainEventsCache = new ArrayList<>();
  var localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
  localDomainEventDispatcher.reset();
  localDomainEventDispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEventsCache));
  
  Result<ExperimentId, RuntimeException> result = Result.<Experiment, RuntimeException>fromValue(
          Experiment.create(experimentName))
      .onValue(exp -> exp.addAnalytes(analytes))
      .onValue(exp -> exp.addSpecies(species))
      .onValue(exp -> exp.addSpecimens(specimens))
      .onValue(experiment -> {
        project.addExperiment(experiment);
        projectRepository.update(project);
      })
      .map(Experiment::experimentId);
      
  // Dispatch events after successful experiment creation
  if (result.error().isEmpty()) {
    domainEventsCache.forEach(domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
  }
  
  return result;
}