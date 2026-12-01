@Override 
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) { 
    return visitNonNullFormula(ctx);
}

private Formula visitNonNullFormula(FormulaContext ctx) {
    // Check for unary operators first
    if (ctx.notfmla() != null) return visitNotfmla(ctx.notfmla());
    if (ctx.kfmla() != null) return visitKfmla(ctx.kfmla());
    
    // Check for binary operators
    if (ctx.andfmla() != null) return visitAndfmla(ctx.andfmla());
    if (ctx.orfmla() != null) return visitOrfmla(ctx.orfmla());
    if (ctx.implfmla() != null) return visitImplfmla(ctx.implfmla());
    
    // Check for comparison operators
    if (ctx.geqfmla() != null) return visitGeqfmla(ctx.geqfmla());
    if (ctx.gtfmla() != null) return visitGtfmla(ctx.gtfmla());
    
    // Check for causal relationships
    if (ctx.affectsfmla() != null) return visitAffectsfmla(ctx.affectsfmla());
    if (ctx.affectsnegfmla() != null) return visitAffectsnegfmla(ctx.affectsnegfmla());
    if (ctx.affectsposfmla() != null) return visitAffectsposfmla(ctx.affectsposfmla());
    if (ctx.causesfmla() != null) return visitCausesfmla(ctx.causesfmla());
    if (ctx.pcausesfmla() != null) return visitPcausesfmla(ctx.pcausesfmla());
    if (ctx.scausesfmla() != null) return visitScausesfmla(ctx.scausesfmla());
    if (ctx.explainsfmla() != null) return visitExplainsfmla(ctx.explainsfmla());
    if (ctx.preventsfmla() != null) return visitPreventsfmla(ctx.preventsfmla());
    
    // Check for quantifiers
    if (ctx.existsfmla() != null) return visitExistsfmla(ctx.existsfmla());
    if (ctx.forallfmla() != null) return visitForallfmla(ctx.forallfmla());
    
    // Check for modal operators
    if (ctx.mustfmla() != null) return visitMustfmla(ctx.mustfmla());
    if (ctx.mayfmla() != null) return visitMayfmla(ctx.mayfmla());
    
    // Check for action formulas
    if (ctx.interventionfmla() != null) return visitInterventionfmla(ctx.interventionfmla());
    if (ctx.consequencefmla() != null) return visitConsequencefmla(ctx.consequencefmla());
    if (ctx.ifmla() != null) return visitIfmla(ctx.ifmla());
    if (ctx.goalfmla() != null) return visitGoalfmla(ctx.goalfmla());
    if (ctx.meansfmla() != null) return visitMeansfmla(ctx.meansfmla());
    
    // Check for atomic formulas
    if (ctx.atomfmla() != null) return visitAtomfmla(ctx.atomfmla());
    if (ctx.stringfmla() != null) return visitStringfmla(ctx.stringfmla());
    
    return visitChildren(ctx); 
}