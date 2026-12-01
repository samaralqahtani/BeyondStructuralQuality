public int compareTo(Object o) {
		if (!(o instanceof Formula)) {
			return 1;
		}
		
		Formula of = (Formula) o;
		int orderComparison = Integer.compare(ordernum(), of.ordernum());
		
		if (orderComparison != 0) {
			return orderComparison;
		}
		
		return compareByType(of);
	}
	
	private int compareByType(Formula of) {
		if (this instanceof FormulaString) {
			return compareFormulaString((FormulaString) this, (FormulaString) of);
		}
		
		if (isUnaryFormula()) {
			return compareUnaryFormulas(of);
		}
		
		if (isBinaryFormula()) {
			return compareBinaryFormulas(of);
		}
		
		// Cheating but I can't be bothered to set up compareTo on Terms
		return this.toString().compareTo(of.toString());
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
	
	private int compareFormulaString(FormulaString thisFormula, FormulaString otherFormula) {
		return thisFormula.getString().compareTo(otherFormula.getString());
	}
	
	private int compareUnaryFormulas(Formula of) {
		return f1.compareTo(of.f1);
	}
	
	private int compareBinaryFormulas(Formula of) {
		int firstComparison = f1.compareTo(of.f1);
		if (firstComparison != 0) {
			return firstComparison;
		}
		return f2.compareTo(of.f2);
	}