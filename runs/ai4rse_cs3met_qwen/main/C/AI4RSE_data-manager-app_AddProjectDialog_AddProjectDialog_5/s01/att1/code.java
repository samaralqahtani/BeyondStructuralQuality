public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, TerminologyService terminologyService) {
  super();
  initializeDialog(projectInformationService, financeService, personLookupService, speciesLookupService, terminologyService);
}

private void initializeDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, TerminologyService terminologyService) {
  addClassName("add-project-dialog");
  validateConstructorParameters(projectInformationService, financeService, personLookupService, speciesLookupService);
  
  initializeLayouts(projectInformationService, financeService, personLookupService, speciesLookupService, terminologyService);
  stepContent = new HashMap<>();
  
  setupUI();
  setupStepper();
  setupButtons();
  setupFooter();
  
  setEscAction(it -> onCancelClicked());
}

private void validateConstructorParameters(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService) {
  requireNonNull(projectInformationService, "project information service must not be null");
  requireNonNull(financeService, "financeService must not be null");
  requireNonNull(personLookupService, "personLookupService must not be null");
  requireNonNull(speciesLookupService, "ontologyTermInformationService must not be null");
}

private void initializeLayouts(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService) {
  this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  this.fundingInformationLayout = new FundingInformationLayout();
  this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  this.experimentalInformationLayout = new ExperimentalInformationLayout(
      speciesLookupService, terminologyService);
}

private void setupUI() {
  setHeaderTitle("Create Project");
  dialogContent = new Div();
  dialogContent.addClassName("layout-container");

  add(generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());
}

private void setupStepper() {
  stepper = new Stepper(this::createArrowSpan);
  
  StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  stepper.setSelectedStep(projectDesign);
  
  setDialogContent(stepper.getFirstStep());
  
  stepper.addStepSelectionListener(
      stepSelectedEvent -> {
        setDialogContent(stepSelectedEvent.getSelectedStep());
        adaptFooterButtons(stepSelectedEvent.getSelectedStep());
      });
}

private void setupButtons() {
  nextButton = new Button("Next");
  nextButton.addClassNames("primary", "next");
  nextButton.addClickListener(this::onNextClicked);

  confirmButton = new Button("Confirm");
  confirmButton.addClassNames("primary", "confirm");
  confirmButton.addClickListener(this::onConfirmClicked);

  backButton = new Button("Back");
  backButton.addClassName("back");
  backButton.addClickListener(this::onBackClicked);
}

private void setupFooter() {
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  cancelButton.addClickListener(clickEvent -> onCancelClicked());

  DialogFooter footer = getFooter();
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(cancelButton, nextButton, confirmButton);
  footer.add(backButton, rightButtons);
  
  adaptFooterButtons(stepper.getFirstStep());
}