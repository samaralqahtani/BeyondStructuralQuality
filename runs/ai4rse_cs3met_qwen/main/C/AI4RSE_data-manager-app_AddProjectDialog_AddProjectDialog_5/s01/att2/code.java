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
  validateInputs(projectInformationService, financeService, personLookupService, speciesLookupService);
  initializeComponents(projectInformationService, financeService, personLookupService, speciesLookupService, terminologyService);
  setupUI();
  configureStepper();
  createButtons();
  setupFooter();
  setEscAction(event -> onCancelClicked());
}

private void validateInputs(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService) {
  requireNonNull(projectInformationService, "project information service must not be null");
  requireNonNull(financeService, "financeService must not be null");
  requireNonNull(personLookupService, "personLookupService must not be null");
  requireNonNull(speciesLookupService, "ontologyTermInformationService must not be null");
}

private void initializeComponents(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService, 
    TerminologyService terminologyService) {
  projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  fundingInformationLayout = new FundingInformationLayout();
  collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  experimentalInformationLayout = new ExperimentalInformationLayout(speciesLookupService, terminologyService);
  stepContent = new HashMap<>();
}

private void setupUI() {
  setHeaderTitle("Create Project");
  dialogContent = new Div();
  dialogContent.addClassName("layout-container");
  stepper = new Stepper(this::createArrowSpan);
  
  add(generateSectionDivider(), stepper, generateSectionDivider(), 
      dialogContent, generateSectionDivider());
}

private void configureStepper() {
  StepIndicator projectDesign = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  stepper.setSelectedStep(projectDesign);
  
  setDialogContent(stepper.getFirstStep());
  stepper.addStepSelectionListener(event -> {
    setDialogContent(event.getSelectedStep());
    adaptFooterButtons(event.getSelectedStep());
  });
}

private void createButtons() {
  createNavigationButtons();
  createControlButtons();
}

private void createNavigationButtons() {
  nextButton = new Button("Next");
  nextButton.addClassNames("primary", "next");
  nextButton.addClickListener(this::onNextClicked);

  backButton = new Button("Back");
  backButton.addClassName("back");
  backButton.addClickListener(this::onBackClicked);
}

private void createControlButtons() {
  confirmButton = new Button("Confirm");
  confirmButton.addClassNames("primary", "confirm");
  confirmButton.addClickListener(this::onConfirmClicked);
}

private void setupFooter() {
  Button cancelButton = createCancelButton();
  DialogFooter footer = getFooter();
  
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(cancelButton, nextButton, confirmButton);
  
  footer.add(backButton, rightButtons);
  adaptFooterButtons(stepper.getFirstStep());
}

private Button createCancelButton() {
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  cancelButton.addClickListener(event -> onCancelClicked());
  return cancelButton;
}