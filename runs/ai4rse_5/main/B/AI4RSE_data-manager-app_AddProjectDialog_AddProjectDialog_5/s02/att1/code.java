public AddProjectDialog(ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService) {
  super();

  projectDesignLayout = new ProjectDesignLayout(
      requireNonNull(projectInformationService, "projectInformationService must not be null"),
      requireNonNull(financeService, "financeService must not be null"));
  fundingInformationLayout = new FundingInformationLayout();
  collaboratorsLayout = new CollaboratorsLayout(
      requireNonNull(personLookupService, "personLookupService must not be null"));
  experimentalInformationLayout = new ExperimentalInformationLayout(
      requireNonNull(speciesLookupService, "speciesLookupService must not be null"),
      requireNonNull(terminologyService, "terminologyService must not be null"));

  stepContent = new HashMap<>();
  dialogContent = new Div();
  stepper = new Stepper(this::createArrowSpan);
  nextButton = createNextButton();
  confirmButton = createConfirmButton();
  backButton = createBackButton();

  initializeDialog();
}

private void initializeDialog() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");

  dialogContent.addClassName("layout-container");
  addDialogSections();

  StepIndicator firstStep = initializeSteps();
  initializeStepSelection(firstStep);
  initializeFooter();
  setEscAction(ignored -> onCancelClicked());
}

private void addDialogSections() {
  add(
      generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());
}

private StepIndicator initializeSteps() {
  StepIndicator firstStep = addStep(stepper, "Project Design", projectDesignLayout);
  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);
  stepper.setSelectedStep(firstStep);
  return firstStep;
}

private void initializeStepSelection(StepIndicator firstStep) {
  setDialogContent(firstStep);
  adaptFooterButtons(firstStep);

  stepper.addStepSelectionListener(event -> {
    StepIndicator selectedStep = event.getSelectedStep();
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
  });
}

private void initializeFooter() {
  Button cancelButton = new Button("Cancel");
  cancelButton.addClassName("cancel");
  cancelButton.addClickListener(ignored -> onCancelClicked());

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