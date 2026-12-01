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

    Project project = optionalProject.get();
    List<DomainEvent> domainEventsCache = initializeDomainEventDispatcher();

    return createAndAddExperimentToProject(experimentName, species, specimens, analytes, project, domainEventsCache);
}

private void validateInputs(ProjectId projectId, String experimentName, List<OntologyTerm> species, 
                            List<OntologyTerm> specimens, List<OntologyTerm> analytes) {
    requireNonNull(projectId, "project id must not be null during experiment creation");

    if (experimentName == null || experimentName.isBlank()) {
        throw new IllegalArgumentException("Experiment name must not be blank");
    }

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

private List<DomainEvent> initializeDomainEventDispatcher() {
    List<DomainEvent> domainEventsCache = new ArrayList<>();
    LocalDomainEventDispatcher localDomainEventDispatcher = LocalDomainEventDispatcher.instance();
    localDomainEventDispatcher.reset();
    localDomainEventDispatcher.subscribe(new ExperimentCreatedDomainEventSubscriber(domainEventsCache));
    return domainEventsCache;
}

private Result<ExperimentId, RuntimeException> createAndAddExperimentToProject(
        String experimentName,
        List<OntologyTerm> species,
        List<OntologyTerm> specimens,
        List<OntologyTerm> analytes,
        Project project,
        List<DomainEvent> domainEventsCache) {

    return Result.<Experiment, RuntimeException>fromValue(Experiment.create(experimentName))
            .onValue(exp -> exp.addAnalytes(analytes))
            .onValue(exp -> exp.addSpecies(species))
            .onValue(exp -> exp.addSpecimens(specimens))
            .onValue(experiment -> {
                project.addExperiment(experiment);
                projectRepository.update(project);
            })
            .map(Experiment::experimentId)
            .onValue(experimentId -> dispatchDomainEvents(domainEventsCache));
}

private void dispatchDomainEvents(List<DomainEvent> domainEventsCache) {
    DomainEventDispatcher dispatcher = DomainEventDispatcher.instance();
    domainEventsCache.forEach(dispatcher::dispatch);
}