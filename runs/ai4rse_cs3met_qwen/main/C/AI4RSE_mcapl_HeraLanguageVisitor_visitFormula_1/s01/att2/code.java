@Override 
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) { 
    // Direct delegation methods - each checks if the context is non-null and delegates
    Formula result = tryDelegate(ctx.affectsfmla(), this::visitAffectsfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.affectsnegfmla(), this::visitAffectsnegfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.affectsposfmla(), this::visitAffectsposfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.andfmla(), this::visitAndfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.atomfmla(), this::visitAtomfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.orfmla(), this::visitOrfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.implfmla(), this::visitImplfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.notfmla(), this::visitNotfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.causesfmla(), this::visitCausesfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.pcausesfmla(), this::visitPcausesfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.scausesfmla(), this::visitScausesfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.existsfmla(), this::visitExistsfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.forallfmla(), this::visitForallfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.mustfmla(), this::visitMustfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.mayfmla(), this::visitMayfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.geqfmla(), this::visitGeqfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.gtfmla(), this::visitGtfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.interventionfmla(), this::visitInterventionfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.consequencefmla(), this::visitConsequencefmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.preventsfmla(), this::visitPreventsfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.stringfmla(), this::visitStringfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.explainsfmla(), this::visitExplainsfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.kfmla(), this::visitKfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.ifmla(), this::visitIfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.goalfmla(), this::visitGoalfmla);
    if (result != null) return result;
    
    result = tryDelegate(ctx.meansfmla(), this::visitMeansfmla);
    if (result != null) return result;
    
    return visitChildren(ctx); 
}

private <T> Formula tryDelegate(T context, java.util.function.Function<T, Formula> visitor) {
    return context != null ? visitor.apply(context) : null;
}