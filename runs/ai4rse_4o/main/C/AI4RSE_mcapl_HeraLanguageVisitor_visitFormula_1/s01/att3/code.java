@Override
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) {
    if (ctx == null) {
        return visitChildren(ctx);
    }

    // Map of formula type suppliers to their corresponding visitor methods
    Map<Supplier<?>, Function<Object, Formula>> formulaHandlers = Map.of(
        ctx::affectsfmla, this::visitAffectsfmla,
        ctx::affectsnegfmla, this::visitAffectsnegfmla,
        ctx::affectsposfmla, this::visitAffectsposfmla,
        ctx::andfmla, this::visitAndfmla,
        ctx::atomfmla, this::visitAtomfmla,
        ctx::orfmla, this::visitOrfmla,
        ctx::implfmla, this::visitImplfmla,
        ctx::notfmla, this::visitNotfmla,
        ctx::causesfmla, this::visitCausesfmla,
        ctx::pcausesfmla, this::visitPcausesfmla,
        ctx::scausesfmla, this::visitScausesfmla,
        ctx::existsfmla, this::visitExistsfmla,
        ctx::forallfmla, this::visitForallfmla,
        ctx::mustfmla, this::visitMustfmla,
        ctx::mayfmla, this::visitMayfmla,
        ctx::geqfmla, this::visitGeqfmla,
        ctx::gtfmla, this::visitGtfmla,
        ctx::interventionfmla, this::visitInterventionfmla,
        ctx::consequencefmla, this::visitConsequencefmla,
        ctx::preventsfmla, this::visitPreventsfmla,
        ctx::stringfmla, this::visitStringfmla,
        ctx::explainsfmla, this::visitExplainsfmla,
        ctx::kfmla, this::visitKfmla,
        ctx::ifmla, this::visitIfmla,
        ctx::goalfmla, this::visitGoalfmla,
        ctx::meansfmla, this::visitMeansfmla
    );

    // Iterate through the map and invoke the appropriate visitor if condition is met
    for (Map.Entry<Supplier<?>, Function<Object, Formula>> entry : formulaHandlers.entrySet()) {
        Object formulaContext = entry.getKey().get();
        if (formulaContext != null) {
            return entry.getValue().apply(formulaContext);
        }
    }

    return visitChildren(ctx);
}