public Result<ExperimentId, RuntimeException> addExperimentToProject(
        ProjectId projectId,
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

private void validateInputs(ProjectId projectId, String experimentName, 
                            List<OntologyTerm> species, List<OntologyTerm> specimens, 
                            List<OntologyTerm> analytes) {
    requireNonNull(projectId, "project id must not be null during experiment creation");

    if (experimentName == null || experimentName.isBlank()) {
        throw new IllegalArgumentException("Experiment name must not be blank");
    }

    validateCollection(species, ErrorCode.NO_SPECIES_DEFINED);
    validateCollection(specimens, ErrorCode.NO_SPECIMEN_DEFINED);
    validateCollection(analytes, ErrorCode.NO_ANALYTE_DEFINED);
}

private void validateCollection(List<OntologyTerm> collection, ErrorCode errorCode) {
    if (CollectionUtils.isEmpty(collection)) {
        throw new ApplicationException(errorCode, ErrorParameters.of(collection));
    }
}

private List<DomainEvent> initializeDomainEventDispatcher() {
    List<DomainEvent> domainEventsCache = new ArrayList<>();
    LocalDomainEventDispatcher dispatcher = LocalDomainEventDispatcher.instance();
    dispatcher.reset();
    dispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEventsCache));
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
    DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
    domainEventsCache.forEach(dispatcher::dispatch);
}