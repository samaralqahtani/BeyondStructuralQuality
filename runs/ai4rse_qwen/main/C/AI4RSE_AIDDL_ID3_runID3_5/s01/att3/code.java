private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
    Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
    
    PartitionAnalysis analysis = analyzePartitions(partitions);
    
    // Base case: no attributes left or all examples have same label
    if ( attributes.isEmpty() || analysis.maxCount == examples.size() ) {
        return createLeafNode(analysis);
    }

    // Find the attribute with maximum information gain
    AttributeGain bestAttribute = findBestAttribute(attributes, examples, labelIdx, values);

    // Build the decision tree for the selected attribute
    return buildDecisionTree(bestAttribute.argMax, examples, labelIdx, attributes, attNames, values, analysis.mostCommon, analysis.leftovers);
}

private static class PartitionAnalysis {
    final int maxCount;
    final Term mostCommon;
    final Set<Term> leftovers;
    
    PartitionAnalysis(int maxCount, Term mostCommon, Set<Term> leftovers) {
        this.maxCount = maxCount;
        this.mostCommon = mostCommon;
        this.leftovers = leftovers;
    }
}

private static class AttributeGain {
    final double maxGain;
    final int argMax;
    
    AttributeGain(double maxGain, int argMax) {
        this.maxGain = maxGain;
        this.argMax = argMax;
    }
}

private PartitionAnalysis analyzePartitions(Map<Term, ListTerm> partitions) {
    int max = 0;
    Term mostCommon = null;
    Set<Term> leftovers = new LinkedHashSet<>();
    
    for (Map.Entry<Term, ListTerm> entry : partitions.entrySet()) {
        int size = entry.getValue().size();
        if (size > max) {
            max = size;
            mostCommon = entry.getKey();
        }
        if (size > 0) {
            leftovers.add(entry.getKey());
        }
    }
    
    return new PartitionAnalysis(max, mostCommon, leftovers);
}

private Term createLeafNode(PartitionAnalysis analysis) {
    if (includeAllLeafes && analysis.leftovers.size() > 1) {
        return Term.set(analysis.leftovers);
    }
    return analysis.mostCommon;
}

private AttributeGain findBestAttribute(List<Integer> attributes, ListTerm examples, int labelIdx, List<List<Term>> values) {
    double max_gain = -1.0;
    int argMax = -1;
    
    for (Integer attIdx : attributes) {
        double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
        if (gain > max_gain) {
            max_gain = gain;
            argMax = attIdx;
        }
    }
    
    return new AttributeGain(max_gain, argMax);
}

private Term buildDecisionTree(int argMax, ListTerm examples, int labelIdx, List<Integer> attributes, 
                              List<Term> attNames, List<List<Term>> values, Term mostCommon, Set<Term> leftovers) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> attPartitions = partition(examples, argMax, values.get(argMax));
    
    for (Term v : values.get(argMax)) {
        Term condition = Term.tuple(Term.sym("="), attNames.get(argMax), v);
        
        if (attPartitions.get(v).size() == 0) {
            // Empty partition - use most common value or all leftovers
            Term leafValue = (includeAllLeafes && leftovers.size() > 1) ? 
                            Term.set(leftovers) : mostCommon;
            children.add(Term.tuple(condition, leafValue));
        } else {
            // Recursive call with remaining attributes
            List<Integer> newAtts = new ArrayList<>();
            for (Integer idx : attributes) {
                if (idx != argMax) {
                    newAtts.add(idx);
                }
            }
            Term subTree = runID3(attPartitions.get(v), labelIdx, newAtts, attNames, values);
            children.add(Term.tuple(condition, subTree));
        }
    }
    
    return Term.list(children);
}