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
			FormulaString os = (FormulaString) o;
			return ((FormulaString) this).getString().compareTo(os.getString());
		}
		
		if (isUnaryFormula(this)) {
			return f1.compareTo(of.f1);
		}
		
		if (isBinaryFormula(this)) {
			int f1Comparison = f1.compareTo(of.f1);
			if (f1Comparison != 0) {
				return f1Comparison;
			}
			return f2.compareTo(of.f2);
		}
		
		// Cheating but I can't be bothered to set up compareTo on Terms
		return this.toString().compareTo(of.toString());
	}
	
	private boolean isUnaryFormula(Formula formula) {
		return formula instanceof Atom || formula instanceof Not || formula instanceof I || 
			   formula instanceof hera.language.Goal || formula instanceof Must || 
			   formula instanceof May || formula instanceof K || formula instanceof Consequence;
	}
	
	private boolean isBinaryFormula(Formula formula) {
		return formula instanceof Or || formula instanceof And || formula instanceof Impl || 
			   formula instanceof AffectsPos || formula instanceof AffectsNeg || 
			   formula instanceof Means || formula instanceof Causes || 
			   formula instanceof PCauses || formula instanceof SCauses || 
			   formula instanceof Explains || formula instanceof Prevents || 
			   formula instanceof Intervention || formula instanceof Exists || 
			   formula instanceof Forall || formula instanceof Gt || formula instanceof Geq;
	}