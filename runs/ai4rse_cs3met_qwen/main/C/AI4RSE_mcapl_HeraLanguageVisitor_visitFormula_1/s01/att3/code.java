@Override 
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) { 
    // Map of context checkers to their corresponding visitors
    java.util.Map<java.util.function.Supplier<Boolean>, java.util.function.Supplier<Formula>> dispatchMap = 
        java.util.Map.ofEntries(
            java.util.Map.entry(() -> ctx.affectsfmla() != null, () -> visitAffectsfmla(ctx.affectsfmla())),
            java.util.Map.entry(() -> ctx.affectsnegfmla() != null, () -> visitAffectsnegfmla(ctx.affectsnegfmla())),
            java.util.Map.entry(() -> ctx.affectsposfmla() != null, () -> visitAffectsposfmla(ctx.affectsposfmla())),
            java.util.Map.entry(() -> ctx.andfmla() != null, () -> visitAndfmla(ctx.andfmla())),
            java.util.Map.entry(() -> ctx.atomfmla() != null, () -> visitAtomfmla(ctx.atomfmla())),
            java.util.Map.entry(() -> ctx.orfmla() != null, () -> visitOrfmla(ctx.orfmla())),
            java.util.Map.entry(() -> ctx.implfmla() != null, () -> visitImplfmla(ctx.implfmla())),
            java.util.Map.entry(() -> ctx.notfmla() != null, () -> visitNotfmla(ctx.notfmla())),
            java.util.Map.entry(() -> ctx.causesfmla() != null, () -> visitCausesfmla(ctx.causesfmla())),
            java.util.Map.entry(() -> ctx.pcausesfmla() != null, () -> visitPcausesfmla(ctx.pcausesfmla())),
            java.util.Map.entry(() -> ctx.scausesfmla() != null, () -> visitScausesfmla(ctx.scausesfmla())),
            java.util.Map.entry(() -> ctx.existsfmla() != null, () -> visitExistsfmla(ctx.existsfmla())),
            java.util.Map.entry(() -> ctx.forallfmla() != null, () -> visitForallfmla(ctx.forallfmla())),
            java.util.Map.entry(() -> ctx.mustfmla() != null, () -> visitMustfmla(ctx.mustfmla())),
            java.util.Map.entry(() -> ctx.mayfmla() != null, () -> visitMayfmla(ctx.mayfmla())),
            java.util.Map.entry(() -> ctx.geqfmla() != null, () -> visitGeqfmla(ctx.geqfmla())),
            java.util.Map.entry(() -> ctx.gtfmla() != null, () -> visitGtfmla(ctx.gtfmla())),
            java.util.Map.entry(() -> ctx.interventionfmla() != null, () -> visitInterventionfmla(ctx.interventionfmla())),
            java.util.Map.entry(() -> ctx.consequencefmla() != null, () -> visitConsequencefmla(ctx.consequencefmla())),
            java.util.Map.entry(() -> ctx.preventsfmla() != null, () -> visitPreventsfmla(ctx.preventsfmla())),
            java.util.Map.entry(() -> ctx.stringfmla() != null, () -> visitStringfmla(ctx.stringfmla())),
            java.util.Map.entry(() -> ctx.explainsfmla() != null, () -> visitExplainsfmla(ctx.explainsfmla())),
            java.util.Map.entry(() -> ctx.kfmla() != null, () -> visitKfmla(ctx.kfmla())),
            java.util.Map.entry(() -> ctx.ifmla() != null, () -> visitIfmla(ctx.ifmla())),
            java.util.Map.entry(() -> ctx.goalfmla() != null, () -> visitGoalfmla(ctx.goalfmla())),
            java.util.Map.entry(() -> ctx.meansfmla() != null, () -> visitMeansfmla(ctx.meansfmla()))
        );
    
    // Find first matching context and execute its visitor
    return dispatchMap.entrySet().stream()
        .filter(entry -> entry.getKey().get())
        .map(java.util.Map.Entry::getValue)
        .findFirst()
        .map(java.util.function.Supplier::get)
        .orElse(visitChildren(ctx));
}