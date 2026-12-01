public int compareTo(Object o) {
		if (!(o instanceof Formula)) {
			return 1;
		}
		
		Formula of = (Formula) o;
		int thisOrder = ordernum();
		int otherOrder = of.ordernum();
		
		if (thisOrder != otherOrder) {
			return Integer.compare(thisOrder, otherOrder);
		}
		
		if (this instanceof FormulaString) {
			return compareFormulaString(of);
		}
		
		if (isUnaryFormula()) {
			return compareUnaryFormula(of);
		}
		
		if (isBinaryFormula()) {
			return compareBinaryFormula(of);
		}
		
		// Cheating but I can't be bothered to set up compareTo on Terms
		return this.toString().compareTo(of.toString());
	}
	
	private int compareFormulaString(Formula of) {
		FormulaString thiss = (FormulaString) this;
		FormulaString os = (FormulaString) of;
		return thiss.getString().compareTo(os.getString());
	}
	
	private boolean isUnaryFormula() {
		return this instanceof Atom || this instanceof Not || this instanceof I || 
			   this instanceof hera.language.Goal || this instanceof Must || 
			   this instanceof May || this instanceof K || this instanceof Consequence;
	}
	
	private int compareUnaryFormula(Formula of) {
		return f1.compareTo(of.f1);
	}
	
	private boolean isBinaryFormula() {
		return this instanceof Or || this instanceof And || this instanceof Impl || 
			   this instanceof AffectsPos || this instanceof AffectsNeg || 
			   this instanceof Means || this instanceof Causes || this instanceof PCauses ||
			   this instanceof SCauses || this instanceof Explains || this instanceof Prevents || 
			   this instanceof Intervention || this instanceof Exists || this instanceof Forall || 
			   this instanceof Gt || this instanceof Geq;
	}
	
	private int compareBinaryFormula(Formula of) {
		int f1Comparison = f1.compareTo(of.f1);
		if (f1Comparison != 0) {
			return f1Comparison;
		}
		return f2.compareTo(of.f2);
	}