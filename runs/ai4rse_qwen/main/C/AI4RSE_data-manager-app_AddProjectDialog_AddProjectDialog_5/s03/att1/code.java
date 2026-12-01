public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, 
    TerminologyService terminologyService) {
  super();
  initializeDialog();
  
  requireNonNull(projectInformationService, "project information service must not be null");
  requireNonNull(financeService, "financeService must not be null");
  requireNonNull(personLookupService, "personLookupService must not be null");
  requireNonNull(speciesLookupService, "ontologyTermInformationService must not be null");
  
  this.projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  this.fundingInformationLayout = new FundingInformationLayout();
  this.collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  this.experimentalInformationLayout = new ExperimentalInformationLayout(speciesLookupService, terminologyService);
  
  initializeStepContent();
  initializeStepper();
  initializeDialogContent();
  initializeFooter();
}

private void initializeDialog() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");
  dialogContent = new Div();
  dialogContent.addClassName("layout-container");
  stepContent = new HashMap<>();
  stepper = new Stepper(this::createArrowSpan);
}

private void initializeStepContent() {
  add(generateSectionDivider(), stepper, generateSectionDivider(), dialogContent, generateSectionDivider());
  StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  stepper.setSelectedStep(projectDesign);
}

private void initializeStepper() {
  stepper.addStepSelectionListener(stepSelectedEvent -> {
    setDialogContent(stepSelectedEvent.getSelectedStep());
    adaptFooterButtons(stepSelectedEvent.getSelectedStep());
  });
}

private void initializeDialogContent() {
  nextButton = new Button("Next");
  nextButton.addClassNames("primary", "next");
  nextButton.addClickListener(this::onNextClicked);

  confirmButton = new Button("Confirm");
  confirmButton.addClassNames("primary", "confirm");
  confirmButton.addClickListener(this::onConfirmClicked);

  setDialogContent(stepper.getFirstStep());
}

private void initializeFooter() {
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  cancelButton.addClickListener(clickEvent -> onCancelClicked());
  
  backButton = new Button("Back");
  backButton.addClassName("back");
  backButton.addClickListener(this::onBackClicked);

  DialogFooter footer = getFooter();
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(cancelButton, nextButton, confirmButton);
  footer.add(backButton, rightButtons);
  adaptFooterButtons(stepper.getFirstStep());
  setEscAction(it -> onCancelClicked());
}