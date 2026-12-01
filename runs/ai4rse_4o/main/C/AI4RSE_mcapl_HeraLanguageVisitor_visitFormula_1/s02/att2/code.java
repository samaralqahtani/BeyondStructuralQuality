@Override
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) {
    if (ctx == null) {
        return visitChildren(ctx);
    }

    if (ctx.affectsfmla() != null) {
        return visitAffectsfmla(ctx.affectsfmla());
    }
    if (ctx.affectsnegfmla() != null) {
        return visitAffectsnegfmla(ctx.affectsnegfmla());
    }
    if (ctx.affectsposfmla() != null) {
        return visitAffectsposfmla(ctx.affectsposfmla());
    }
    if (ctx.andfmla() != null) {
        return visitAndfmla(ctx.andfmla());
    }
    if (ctx.atomfmla() != null) {
        return visitAtomfmla(ctx.atomfmla());
    }
    if (ctx.orfmla() != null) {
        return visitOrfmla(ctx.orfmla());
    }
    if (ctx.implfmla() != null) {
        return visitImplfmla(ctx.implfmla());
    }
    if (ctx.notfmla() != null) {
        return visitNotfmla(ctx.notfmla());
    }
    if (ctx.causesfmla() != null) {
        return visitCausesfmla(ctx.causesfmla());
    }
    if (ctx.pcausesfmla() != null) {
        return visitPcausesfmla(ctx.pcausesfmla());
    }
    if (ctx.scausesfmla() != null) {
        return visitScausesfmla(ctx.scausesfmla());
    }
    if (ctx.existsfmla() != null) {
        return visitExistsfmla(ctx.existsfmla());
    }
    if (ctx.forallfmla() != null) {
        return visitForallfmla(ctx.forallfmla());
    }
    if (ctx.mustfmla() != null) {
        return visitMustfmla(ctx.mustfmla());
    }
    if (ctx.mayfmla() != null) {
        return visitMayfmla(ctx.mayfmla());
    }
    if (ctx.geqfmla() != null) {
        return visitGeqfmla(ctx.geqfmla());
    }
    if (ctx.gtfmla() != null) {
        return visitGtfmla(ctx.gtfmla());
    }
    if (ctx.interventionfmla() != null) {
        return visitInterventionfmla(ctx.interventionfmla());
    }
    if (ctx.consequencefmla() != null) {
        return visitConsequencefmla(ctx.consequencefmla());
    }
    if (ctx.preventsfmla() != null) {
        return visitPreventsfmla(ctx.preventsfmla());
    }
    if (ctx.stringfmla() != null) {
        return visitStringfmla(ctx.stringfmla());
    }
    if (ctx.explainsfmla() != null) {
        return visitExplainsfmla(ctx.explainsfmla());
    }
    if (ctx.kfmla() != null) {
        return visitKfmla(ctx.kfmla());
    }
    if (ctx.ifmla() != null) {
        return visitIfmla(ctx.ifmla());
    }
    if (ctx.goalfmla() != null) {
        return visitGoalfmla(ctx.goalfmla());
    }
    if (ctx.meansfmla() != null) {
        return visitMeansfmla(ctx.meansfmla());
    }

    return visitChildren(ctx);
}