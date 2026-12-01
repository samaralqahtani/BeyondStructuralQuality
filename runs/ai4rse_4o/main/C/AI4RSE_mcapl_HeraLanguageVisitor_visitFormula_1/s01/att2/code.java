@Override
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) {
    if (ctx == null) {
        return visitChildren(ctx);
    }

    // Define an array of handlers for each formula type
    FormulaHandler[] handlers = new FormulaHandler[]{
        new FormulaHandler(ctx::affectsfmla, this::visitAffectsfmla),
        new FormulaHandler(ctx::affectsnegfmla, this::visitAffectsnegfmla),
        new FormulaHandler(ctx::affectsposfmla, this::visitAffectsposfmla),
        new FormulaHandler(ctx::andfmla, this::visitAndfmla),
        new FormulaHandler(ctx::atomfmla, this::visitAtomfmla),
        new FormulaHandler(ctx::orfmla, this::visitOrfmla),
        new FormulaHandler(ctx::implfmla, this::visitImplfmla),
        new FormulaHandler(ctx::notfmla, this::visitNotfmla),
        new FormulaHandler(ctx::causesfmla, this::visitCausesfmla),
        new FormulaHandler(ctx::pcausesfmla, this::visitPcausesfmla),
        new FormulaHandler(ctx::scausesfmla, this::visitScausesfmla),
        new FormulaHandler(ctx::existsfmla, this::visitExistsfmla),
        new FormulaHandler(ctx::forallfmla, this::visitForallfmla),
        new FormulaHandler(ctx::mustfmla, this::visitMustfmla),
        new FormulaHandler(ctx::mayfmla, this::visitMayfmla),
        new FormulaHandler(ctx::geqfmla, this::visitGeqfmla),
        new FormulaHandler(ctx::gtfmla, this::visitGtfmla),
        new FormulaHandler(ctx::interventionfmla, this::visitInterventionfmla),
        new FormulaHandler(ctx::consequencefmla, this::visitConsequencefmla),
        new FormulaHandler(ctx::preventsfmla, this::visitPreventsfmla),
        new FormulaHandler(ctx::stringfmla, this::visitStringfmla),
        new FormulaHandler(ctx::explainsfmla, this::visitExplainsfmla),
        new FormulaHandler(ctx::kfmla, this::visitKfmla),
        new FormulaHandler(ctx::ifmla, this::visitIfmla),
        new FormulaHandler(ctx::goalfmla, this::visitGoalfmla),
        new FormulaHandler(ctx::meansfmla, this::visitMeansfmla)
    };

    // Iterate through the handlers and invoke the appropriate visitor
    for (FormulaHandler handler : handlers) {
        if (handler.condition.get() != null) {
            return handler.visitor.apply(handler.condition.get());
        }
    }

    return visitChildren(ctx);
}

// Helper class to pair condition and visitor logic
private static class FormulaHandler {
    Supplier<?> condition;
    Function<Object, Formula> visitor;

    FormulaHandler(Supplier<?> condition, Function<Object, Formula> visitor) {
        this.condition = condition;
        this.visitor = visitor;
    }
}