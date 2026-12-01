@Override 
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) { 
    return visitFormulaContext(ctx);
}

private Formula visitFormulaContext(@NotNull HeraParser.FormulaContext ctx) {
    // Group contexts by category for better readability
    if (isLogicalConnective(ctx)) {
        return handleLogicalConnective(ctx);
    } else if (isCausalRelation(ctx)) {
        return handleCausalRelation(ctx);
    } else if (isQuantifier(ctx)) {
        return handleQuantifier(ctx);
    } else if (isModalOperator(ctx)) {
        return handleModalOperator(ctx);
    } else if (isComparison(ctx)) {
        return handleComparison(ctx);
    } else if (isActionRelated(ctx)) {
        return handleActionRelated(ctx);
    } else if (isSpecialFormula(ctx)) {
        return handleSpecialFormula(ctx);
    }
    
    return visitChildren(ctx);
}

// Helper methods for logical connectives
private boolean isLogicalConnective(HeraParser.FormulaContext ctx) {
    return ctx.andfmla() != null || ctx.orfmla() != null || 
           ctx.implfmla() != null || ctx.notfmla() != null || 
           ctx.atomfmla() != null;
}

private Formula handleLogicalConnective(HeraParser.FormulaContext ctx) {
    if (ctx.andfmla() != null) return visitAndfmla(ctx.andfmla());
    if (ctx.orfmla() != null) return visitOrfmla(ctx.orfmla());
    if (ctx.implfmla() != null) return visitImplfmla(ctx.implfmla());
    if (ctx.notfmla() != null) return visitNotfmla(ctx.notfmla());
    if (ctx.atomfmla() != null) return visitAtomfmla(ctx.atomfmla());
    return visitChildren(ctx);
}

// Helper methods for causal relations
private boolean isCausalRelation(HeraParser.FormulaContext ctx) {
    return ctx.affectsfmla() != null || ctx.affectsnegfmla() != null || 
           ctx.affectsposfmla() != null || ctx.causesfmla() != null || 
           ctx.pcausesfmla() != null || ctx.scausesfmla() != null ||
           ctx.explainsfmla() != null;
}

private Formula handleCausalRelation(HeraParser.FormulaContext ctx) {
    if (ctx.affectsfmla() != null) return visitAffectsfmla(ctx.affectsfmla());
    if (ctx.affectsnegfmla() != null) return visitAffectsnegfmla(ctx.affectsnegfmla());
    if (ctx.affectsposfmla() != null) return visitAffectsposfmla(ctx.affectsposfmla());
    if (ctx.causesfmla() != null) return visitCausesfmla(ctx.causesfmla());
    if (ctx.pcausesfmla() != null) return visitPcausesfmla(ctx.pcausesfmla());
    if (ctx.scausesfmla() != null) return visitScausesfmla(ctx.scausesfmla());
    if (ctx.explainsfmla() != null) return visitExplainsfmla(ctx.explainsfmla());
    return visitChildren(ctx);
}

// Helper methods for quantifiers
private boolean isQuantifier(HeraParser.FormulaContext ctx) {
    return ctx.existsfmla() != null || ctx.forallfmla() != null;
}

private Formula handleQuantifier(HeraParser.FormulaContext ctx) {
    if (ctx.existsfmla() != null) return visitExistsfmla(ctx.existsfmla());
    if (ctx.forallfmla() != null) return visitForallfmla(ctx.forallfmla());
    return visitChildren(ctx);
}

// Helper methods for modal operators
private boolean isModalOperator(HeraParser.FormulaContext ctx) {
    return ctx.mustfmla() != null || ctx.mayfmla() != null || ctx.kfmla() != null;
}

private Formula handleModalOperator(HeraParser.FormulaContext ctx) {
    if (ctx.mustfmla() != null) return visitMustfmla(ctx.mustfmla());
    if (ctx.mayfmla() != null) return visitMayfmla(ctx.mayfmla());
    if (ctx.kfmla() != null) return visitKfmla(ctx.kfmla());
    return visitChildren(ctx);
}

// Helper methods for comparisons
private boolean isComparison(HeraParser.FormulaContext ctx) {
    return ctx.geqfmla() != null || ctx.gtfmla() != null;
}

private Formula handleComparison(HeraParser.FormulaContext ctx) {
    if (ctx.geqfmla() != null) return visitGeqfmla(ctx.geqfmla());
    if (ctx.gtfmla() != null) return visitGtfmla(ctx.gtfmla());
    return visitChildren(ctx);
}

// Helper methods for action-related formulas
private boolean isActionRelated(HeraParser.FormulaContext ctx) {
    return ctx.interventionfmla() != null || ctx.consequencefmla() != null || 
           ctx.preventsfmla() != null;
}

private Formula handleActionRelated(HeraParser.FormulaContext ctx) {
    if (ctx.interventionfmla() != null) return visitInterventionfmla(ctx.interventionfmla());
    if (ctx.consequencefmla() != null) return visitConsequencefmla(ctx.consequencefmla());
    if (ctx.preventsfmla() != null) return visitPreventsfmla(ctx.preventsfmla());
    return visitChildren(ctx);
}

// Helper methods for special formulas
private boolean isSpecialFormula(HeraParser.FormulaContext ctx) {
    return ctx.stringfmla() != null || ctx.ifmla() != null || 
           ctx.goalfmla() != null || ctx.meansfmla() != null;
}

private Formula handleSpecialFormula(HeraParser.FormulaContext ctx) {
    if (ctx.stringfmla() != null) return visitStringfmla(ctx.stringfmla());
    if (ctx.ifmla() != null) return visitIfmla(ctx.ifmla());
    if (ctx.goalfmla() != null) return visitGoalfmla(ctx.goalfmla());
    if (ctx.meansfmla() != null) return visitMeansfmla(ctx.meansfmla());
    return visitChildren(ctx);
}