public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService) {
  super();

  requireNonNull(projectInformationService, "projectInformationService must not be null");
  requireNonNull(financeService, "financeService must not be null");
  requireNonNull(personLookupService, "personLookupService must not be null");
  requireNonNull(speciesLookupService, "speciesLookupService must not be null");
  requireNonNull(terminologyService, "terminologyService must not be null");

  projectDesignLayout = new ProjectDesignLayout(projectInformationService, financeService);
  fundingInformationLayout = new FundingInformationLayout();
  collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  experimentalInformationLayout =
      new ExperimentalInformationLayout(speciesLookupService, terminologyService);

  dialogContent = new Div();
  stepper = new Stepper(this::createArrowSpan);
  stepContent = new HashMap<>();

  nextButton = createNextButton();
  confirmButton = createConfirmButton();
  backButton = createBackButton();

  configureDialog();
}

private void configureDialog() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");

  dialogContent.addClassName("layout-container");
  add(
      generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());

  configureSteps();
  configureStepSelection();
  configureFooter();

  setEscAction(ignored -> onCancelClicked());
}

private void configureSteps() {
  StepIndicator firstStep = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);

  stepper.setSelectedStep(firstStep);
  setDialogContent(firstStep);
  adaptFooterButtons(firstStep);
}

private void configureStepSelection() {
  stepper.addStepSelectionListener(event -> {
    StepIndicator selectedStep = event.getSelectedStep();
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
  });
}

private void configureFooter() {
  Button cancelButton = new Button("Cancel", ignored -> onCancelClicked());
  cancelButton.addClassName("cancel");

  Div rightButtons = new Div(cancelButton, nextButton, confirmButton);
  rightButtons.addClassName("footer-right-buttons-container");

  getFooter().add(backButton, rightButtons);
}

private Button createNextButton() {
  Button button = new Button("Next");
  button.addClassNames("primary", "next");
  button.addClickListener(this::onNextClicked);
  return button;
}

private Button createConfirmButton() {
  Button button = new Button("Confirm");
  button.addClassNames("primary", "confirm");
  button.addClickListener(this::onConfirmClicked);
  return button;
}

private Button createBackButton() {
  Button button = new Button("Back");
  button.addClassName("back");
  button.addClickListener(this::onBackClicked);
  return button;
}