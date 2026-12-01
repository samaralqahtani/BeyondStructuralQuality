public void loadTypeFunctions(Container container) {
    final Evaluator evaluator = (Evaluator) getFunction(Uri.EVAL);
    List<Term> modules = new ArrayList<Term>(container.getModuleNames());
    Collections.reverse(modules);

    modules.forEach(module -> {
        if (verbose) {
            Logger.msg("FunReg", "Looking for types in module: " + module);
            Logger.incDepth();
        }

        try {
            Collection<Entry> entries = container.getMatchingEntries(
                    module,
                    Term.sym("#type"),
                    Term.anonymousVar());

            entries.forEach(entry -> {
                Term name = entry.getName();
                SymbolicTerm typeUri;
                boolean generic;
                String registrationMessage;

                if (name instanceof SymbolicTerm) {
                    typeUri = module.asSym().concat(name.asSym());
                    generic = false;
                    registrationMessage = "Registered type: ";
                } else if (name instanceof TupleTerm) {
                    typeUri = module.asSym().concat(name.get(0).asSym());
                    generic = true;
                    registrationMessage = "Registered generic type: ";
                } else {
                    throw new IllegalArgumentException(
                            "#type entry name not symbolic or tuple: " + name);
                }

                Term typeDefinition;
                evaluator.setEvalAllReferences(true);
                try {
                    typeDefinition = evaluator.apply(entry.getValue());
                } finally {
                    evaluator.setEvalAllReferences(false);
                }

                Function typeFunction;
                if (generic) {
                    LockableList arguments = new LockableList();
                    for (int i = 1; i < name.size(); i++) {
                        arguments.add(name.get(i));
                    }

                    Term genericArguments = arguments.size() == 1
                            ? arguments.get(0)
                            : Term.tuple(arguments);

                    typeFunction = new GenericTypeChecker(
                            typeUri,
                            genericArguments,
                            typeDefinition,
                            evaluator,
                            this);
                } else {
                    typeFunction = new TypeChecker(typeDefinition, evaluator);
                }

                if (verbose) {
                    Logger.msg("FunReg", registrationMessage + typeUri);
                }
                addFunction(typeUri, typeFunction);
            });
        } finally {
            if (verbose) {
                Logger.decDepth();
            }
        }
    });
}