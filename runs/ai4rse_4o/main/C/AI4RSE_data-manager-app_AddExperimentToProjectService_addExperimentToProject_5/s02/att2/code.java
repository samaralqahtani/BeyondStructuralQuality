public Result<ExperimentId, RuntimeException> addExperimentToProject(ProjectId projectId,
    String experimentName,
    List<OntologyTerm> species,
    List<OntologyTerm> specimens,
    List<OntologyTerm> analytes) {

    validateInputs(projectId, experimentName, species, specimens, analytes);

    Optional<Project> optionalProject = projectRepository.find(projectId);
    if (optionalProject.isEmpty()) {
        return Result.fromError(new ProjectNotFoundException());
    }

    Project project = optionalProject.get();
    List<DomainEvent> domainEventsCache = initializeDomainEventDispatcher();

    Experiment experiment = createAndPopulateExperiment(experimentName, species, specimens, analytes);
    addExperimentToProjectAndSave(project, experiment);

    dispatchDomainEvents(domainEventsCache);

    return Result.fromValue(experiment.experimentId());
}

private void validateInputs(ProjectId projectId, String experimentName, 
    List<OntologyTerm> species, List<OntologyTerm> specimens, List<OntologyTerm> analytes) {

    requireNonNull(projectId, "project id must not be null during experiment creation");

    if (experimentName == null || experimentName.isBlank()) {
        experimentName = "Unnamed Experiment";
    }

    if (CollectionUtils.isEmpty(species)) {
        throw new ApplicationException(ErrorCode.NO_SPECIES_DEFINED,
            ErrorParameters.of(species));
    }

    if (CollectionUtils.isEmpty(specimens)) {
        throw new ApplicationException(ErrorCode.NO_SPECIMEN_DEFINED,
            ErrorParameters.of(specimens));
    }

    if (CollectionUtils.isEmpty(analytes)) {
        throw new ApplicationException(ErrorCode.NO_ANALYTE_DEFINED,
            ErrorParameters.of(analytes));
    }
}

private List<DomainEvent> initializeDomainEventDispatcher() {
    List<DomainEvent> domainEventsCache = new ArrayList<>();
    LocalDomainEventDispatcher localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
    localDomainEventDispatcher.reset();
    localDomainEventDispatcher.subscribe(
        new ExperimentCreatedDomainEventSubscriber(domainEventsCache));
    return domainEventsCache;
}

private Experiment createAndPopulateExperiment(String experimentName, List<OntologyTerm> species, 
    List<OntologyTerm> specimens, List<OntologyTerm> analytes) {

    Experiment experiment = Experiment.create(experimentName);
    experiment.addSpecies(species);
    experiment.addSpecimens(specimens);
    experiment.addAnalytes(analytes);
    return experiment;
}

private void addExperimentToProjectAndSave(Project project, Experiment experiment) {
    project.addExperiment(experiment);
    projectRepository.update(project);
}

private void dispatchDomainEvents(List<DomainEvent> domainEventsCache) {
    DomainEventDispatcher domainEventDispatcher = DomainEventDispatcher.instance();
    domainEventsCache.forEach(domainEventDispatcher::dispatch);
}