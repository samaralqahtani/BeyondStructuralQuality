public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  requireNonNull(projectId, "project id must not be null during experiment creation");
  
  String validatedExperimentName = validateAndSetDefaultName(experimentName);
  validateOntologyTerms(species, specimens, analytes);
  
  return findProjectAndHandle(projectId, validatedExperimentName, species, specimens, analytes);
}

private String validateAndSetDefaultName(String experimentName) {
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

private Result<ExperimentId, RuntimeException> findProjectAndHandle(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
  
  Optional<Project> optionalProject = projectRepository.find(projectId);
  if (optionalProject.isEmpty()) {
    return Result.fromError(new ProjectNotFoundException());
  }
  
  return createAndAddExperiment(optionalProject.get(), experimentName, species, specimens, analytes);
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
  
  try {
    Experiment experiment = Experiment.create(experimentName);
    experiment.addAnalytes(analytes);
    experiment.addSpecies(species);
    experiment.addSpecimens(specimens);
    
    project.addExperiment(experiment);
    projectRepository.update(project);
    
    domainEventsCache.forEach(domainEvent -> DomainEventDispatcher.instance().dispatch(domainEvent));
    
    return Result.fromValue(experiment.experimentId());
  } catch (RuntimeException e) {
    return Result.fromError(e);
  }
}