public int compareTo(Object o) {
		if (!(o instanceof Formula)) {
			return 1;
		}
		
		Formula of = (Formula) o;
		int orderComparison = Integer.compare(ordernum(), of.ordernum());
		
		if (orderComparison != 0) {
			return orderComparison;
		}
		
		if (this instanceof FormulaString) {
			return compareFormulaString((FormulaString) this, (FormulaString) o);
		}
		
		if (isUnaryFormula()) {
			return f1.compareTo(of.f1);
		}
		
		if (isBinaryFormula()) {
			return compareBinaryFormula(of);
		}
		
		// Cheating but I can't be bothered to set up compareTo on Terms
		return this.toString().compareTo(of.toString());
	}
	
	private int compareFormulaString(FormulaString thisString, FormulaString otherString) {
		return thisString.getString().compareTo(otherString.getString());
	}
	
	private boolean isUnaryFormula() {
		return this instanceof Atom || this instanceof Not || this instanceof I || 
			   this instanceof hera.language.Goal || this instanceof Must || 
			   this instanceof May || this instanceof K || this instanceof Consequence;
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
		int firstComparison = f1.compareTo(of.f1);
		if (firstComparison == 0) {
			return f2.compareTo(of.f2);
		}
		return firstComparison;
	}