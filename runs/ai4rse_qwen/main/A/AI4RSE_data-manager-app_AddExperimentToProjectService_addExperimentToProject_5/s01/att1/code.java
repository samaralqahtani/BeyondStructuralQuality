public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {
    
    validateInputs(projectId, species, specimens, analytes);
    
    Optional<Project> optionalProject = projectRepository.find(projectId);
    if (optionalProject.isEmpty()) {
        return Result.fromError(new ProjectNotFoundException());
    }
    
    return createAndAddExperiment(optionalProject.get(), experimentName, species, specimens, analytes);
}

private void validateInputs(ProjectId projectId, List<OntologyTerm> species, 
                           List<OntologyTerm> specimens, List<OntologyTerm> analytes) {
    requireNonNull(projectId, "project id must not be null during experiment creation");
    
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
    localDomainEventDispatcher.subscribe(
        new ExperimentCreatedDomainEventSubscriber(domainEventsCache));
    
    String name = experimentName.isBlank() ? "Unnamed Experiment" : experimentName;
    
    return Result.<Experiment, RuntimeException>fromValue(Experiment.create(name))
        .onValue(exp -> exp.addAnalytes(analytes))
        .onValue(exp -> exp.addSpecies(species))
        .onValue(exp -> exp.addSpecimens(specimens))
        .onValue(experiment -> {
            project.addExperiment(experiment);
            projectRepository.update(project);
        })
        .map(Experiment::experimentId)
        .onValue(experimentId -> 
            domainEventsCache.forEach(domainEvent -> 
                DomainEventDispatcher.instance().dispatch(domainEvent)));
}