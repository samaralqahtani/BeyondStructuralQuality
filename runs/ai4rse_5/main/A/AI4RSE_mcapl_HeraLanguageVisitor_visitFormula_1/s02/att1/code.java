@Override
public Formula visitFormula(@NotNull HeraParser.FormulaContext ctx) {
	return ctx.getChildCount() == 1
			? visit(ctx.getChild(0))
			: visitChildren(ctx);
}