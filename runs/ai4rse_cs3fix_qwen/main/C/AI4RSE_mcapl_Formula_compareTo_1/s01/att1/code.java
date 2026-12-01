public int compareTo(Object o) {
		if (!(o instanceof Formula)) {
			return 1;
		}
		
		Formula of = (Formula) o;
		int thisOrder = ordernum();
		int thatOrder = of.ordernum();
		
		if (thisOrder != thatOrder) {
			return Integer.compare(thisOrder, thatOrder);
		}
		
		if (this instanceof FormulaString) {
			return compareFormulaString((FormulaString) this, (FormulaString) o);
		}
		
		if (this instanceof Atom || this instanceof Not || this instanceof I || this instanceof hera.language.Goal ||
				this instanceof Must || this instanceof May || this instanceof K || this instanceof Consequence) {
			return f1.compareTo(of.f1);
		}
		
		if (this instanceof Or || this instanceof And || this instanceof Impl || this instanceof AffectsPos || 
				this instanceof AffectsNeg || this instanceof Means || this instanceof Causes || this instanceof PCauses ||
				this instanceof SCauses || this instanceof Explains || this instanceof Prevents || this instanceof Intervention ||
				this instanceof Exists || this instanceof Forall || this instanceof Gt || this instanceof Geq) {
			return compareBinaryFormulas(of);
		}
		
		// Cheating but I can't be bothered to set up compareTo on Terms
		return this.toString().compareTo(of.toString());
	}
	
	private int compareFormulaString(FormulaString thisFormula, FormulaString otherFormula) {
		return thisFormula.getString().compareTo(otherFormula.getString());
	}
	
	private int compareBinaryFormulas(Formula other) {
		int firstComparison = f1.compareTo(other.f1);
		if (firstComparison != 0) {
			return firstComparison;
		}
		return f2.compareTo(other.f2);
	}