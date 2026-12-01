public AddProjectDialog(
    ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService,
    TerminologyService terminologyService) {

  super();
  validateServices(
      projectInformationService,
      financeService,
      personLookupService,
      speciesLookupService);

  projectDesignLayout =
      new ProjectDesignLayout(projectInformationService, financeService);
  fundingInformationLayout = new FundingInformationLayout();
  collaboratorsLayout = new CollaboratorsLayout(personLookupService);
  experimentalInformationLayout =
      new ExperimentalInformationLayout(speciesLookupService, terminologyService);

  stepContent = new HashMap<>();
  dialogContent = createDialogContent();
  stepper = new Stepper(this::createArrowSpan);
  nextButton = createNextButton();
  confirmButton = createConfirmButton();
  backButton = createBackButton();

  configureDialog();
}

private static void validateServices(
    ProjectInformationService projectInformationService,
    FinanceService financeService,
    PersonLookupService personLookupService,
    SpeciesLookupService speciesLookupService) {

  requireNonNull(
      projectInformationService,
      "project information service must not be null");
  requireNonNull(financeService, "financeService must not be null");
  requireNonNull(personLookupService, "personLookupService must not be null");
  requireNonNull(
      speciesLookupService,
      "ontologyTermInformationService must not be null");
}

private Div createDialogContent() {
  Div content = new Div();
  content.addClassName("layout-container");
  return content;
}

private void configureDialog() {
  addClassName("add-project-dialog");
  setHeaderTitle("Create Project");

  add(
      generateSectionDivider(),
      stepper,
      generateSectionDivider(),
      dialogContent,
      generateSectionDivider());

  StepIndicator firstStep = configureSteps();
  configureStepSelection();
  configureFooter();

  stepper.setSelectedStep(firstStep);
  setDialogContent(firstStep);
  adaptFooterButtons(firstStep);
  setEscAction(event -> onCancelClicked());
}

private StepIndicator configureSteps() {
  StepIndicator firstStep =
      addStep(stepper, "Project Design", projectDesignLayout);

  addStep(stepper, "Funding Information", fundingInformationLayout);
  addStep(stepper, "Project Collaborators", collaboratorsLayout);
  addStep(stepper, "Experimental Information", experimentalInformationLayout);

  return firstStep;
}

private void configureStepSelection() {
  stepper.addStepSelectionListener(event -> {
    StepIndicator selectedStep = event.getSelectedStep();
    setDialogContent(selectedStep);
    adaptFooterButtons(selectedStep);
  });
}

private void configureFooter() {
  Div rightButtons = new Div();
  rightButtons.addClassName("footer-right-buttons-container");
  rightButtons.add(createCancelButton(), nextButton, confirmButton);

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

private Button createCancelButton() {
  Button button = new Button("Cancel");
  button.addClassName("cancel");
  button.addClickListener(event -> onCancelClicked());
  return button;
}

private Button createBackButton() {
  Button button = new Button("Back");
  button.addClassName("back");
  button.addClickListener(this::onBackClicked);
  return button;
}