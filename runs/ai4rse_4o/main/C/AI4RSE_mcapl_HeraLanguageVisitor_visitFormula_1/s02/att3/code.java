@Override
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) {
    if (ctx == null) {
        return visitChildren(ctx);
    }

    Map<Function<HeraParser.FormulaContext, Object>, Function<Object, Formula>> formulaVisitors = Map.of(
        HeraParser.FormulaContext::affectsfmla, this::visitAffectsfmla,
        HeraParser.FormulaContext::affectsnegfmla, this::visitAffectsnegfmla,
        HeraParser.FormulaContext::affectsposfmla, this::visitAffectsposfmla,
        HeraParser.FormulaContext::andfmla, this::visitAndfmla,
        HeraParser.FormulaContext::atomfmla, this::visitAtomfmla,
        HeraParser.FormulaContext::orfmla, this::visitOrfmla,
        HeraParser.FormulaContext::implfmla, this::visitImplfmla,
        HeraParser.FormulaContext::notfmla, this::visitNotfmla,
        HeraParser.FormulaContext::causesfmla, this::visitCausesfmla,
        HeraParser.FormulaContext::pcausesfmla, this::visitPcausesfmla,
        HeraParser.FormulaContext::scausesfmla, this::visitScausesfmla,
        HeraParser.FormulaContext::existsfmla, this::visitExistsfmla,
        HeraParser.FormulaContext::forallfmla, this::visitForallfmla,
        HeraParser.FormulaContext::mustfmla, this::visitMustfmla,
        HeraParser.FormulaContext::mayfmla, this::visitMayfmla,
        HeraParser.FormulaContext::geqfmla, this::visitGeqfmla,
        HeraParser.FormulaContext::gtfmla, this::visitGtfmla,
        HeraParser.FormulaContext::interventionfmla, this::visitInterventionfmla,
        HeraParser.FormulaContext::consequencefmla, this::visitConsequencefmla,
        HeraParser.FormulaContext::preventsfmla, this::visitPreventsfmla,
        HeraParser.FormulaContext::stringfmla, this::visitStringfmla,
        HeraParser.FormulaContext::explainsfmla, this::visitExplainsfmla,
        HeraParser.FormulaContext::kfmla, this::visitKfmla,
        HeraParser.FormulaContext::ifmla, this::visitIfmla,
        HeraParser.FormulaContext::goalfmla, this::visitGoalfmla,
        HeraParser.FormulaContext::meansfmla, this::visitMeansfmla
    );

    for (Map.Entry<Function<HeraParser.FormulaContext, Object>, Function<Object, Formula>> entry : formulaVisitors.entrySet()) {
        Object subContext = entry.getKey().apply(ctx);
        if (subContext != null) {
            return entry.getValue().apply(subContext);
        }
    }

    return visitChildren(ctx);
}