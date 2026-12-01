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

    List<DomainEvent> domainEventsCache = initializeDomainEventDispatcher();

    Project project = optionalProject.get();
    Experiment experiment = createExperiment(experimentName, species, specimens, analytes);

    project.addExperiment(experiment);
    projectRepository.update(project);

    dispatchDomainEvents(domainEventsCache);

    return Result.fromValue(experiment.experimentId());
}

private void validateInputs(ProjectId projectId, String experimentName, List<OntologyTerm> species,
    List<OntologyTerm> specimens, List<OntologyTerm> analytes) {

    requireNonNull(projectId, "project id must not be null during experiment creation");

    if (experimentName == null || experimentName.isBlank()) {
        throw new ApplicationException(ErrorCode.INVALID_EXPERIMENT_NAME,
            ErrorParameters.of("Experiment name must not be blank"));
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

private Experiment createExperiment(String experimentName, List<OntologyTerm> species,
    List<OntologyTerm> specimens, List<OntologyTerm> analytes) {

    Experiment experiment = Experiment.create(experimentName);
    experiment.addAnalytes(analytes);
    experiment.addSpecies(species);
    experiment.addSpecimens(specimens);
    return experiment;
}

private void dispatchDomainEvents(List<DomainEvent> domainEventsCache) {
    DomainEventDispatcher domainEventDispatcher = DomainEventDispatcher.instance();
    domainEventsCache.forEach(domainEventDispatcher::dispatch);
}