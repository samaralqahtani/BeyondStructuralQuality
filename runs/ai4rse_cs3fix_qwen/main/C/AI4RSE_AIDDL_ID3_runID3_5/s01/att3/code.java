private Term runID3( ListTerm examples, int labelIdx, List<Integer> attributes, List<Term> attNames, List<List<Term>> values ) {
    Map<Term, ListTerm> partitions = this.partition(examples, labelIdx, values.get(labelIdx));
    
    PartitionStats stats = calculatePartitionStats(partitions);
    
    if ( shouldReturnLeaf(attributes, max, examples.size()) ) {
        return createLeafNode(stats.leftovers, mostCommon);
    }

    int bestAttributeIndex = findBestAttribute(examples, attributes, labelIdx, values);
    
    return buildDecisionTree(examples, labelIdx, attributes, attNames, values, bestAttributeIndex, stats);
}

private PartitionStats calculatePartitionStats(Map<Term, ListTerm> partitions) {
    PartitionStats stats = new PartitionStats();
    
    for ( Term k : partitions.keySet() ) {
        int size = partitions.get(k).size();
        if ( size > stats.maxSize ) {
            stats.maxSize = size;
            stats.mostCommon = k;
        } 
        if ( size > 0 ) {
            stats.leftovers.add(k);
        } 
    }
    
    return stats;
}

private boolean shouldReturnLeaf(List<Integer> attributes, int maxSize, int examplesSize) {
    return attributes.isEmpty() || maxSize == examplesSize;
}

private Term createLeafNode(Set<Term> leftovers, Term mostCommon) {
    if ( includeAllLeafes && leftovers.size() > 1 ) {
        return Term.set(leftovers);
    }
    return mostCommon;
}

private int findBestAttribute(ListTerm examples, List<Integer> attributes, int labelIdx, List<List<Term>> values) {
    double maxGain = -1.0;
    int bestIndex = -1;
    
    for ( Integer attIdx : attributes ) {
        double gain = information_gain(examples, attIdx, labelIdx, values.get(attIdx));
        if ( gain > maxGain ) {
            maxGain = gain;
            bestIndex = attIdx;
        }
    }
    
    return bestIndex;
}

private Term buildDecisionTree(ListTerm examples, int labelIdx, List<Integer> attributes, 
                              List<Term> attNames, List<List<Term>> values, 
                              int bestAttributeIndex, PartitionStats stats) {
    List<TupleTerm> children = new ArrayList<>();
    Map<Term, ListTerm> attPartitions = partition(examples, bestAttributeIndex, values.get(bestAttributeIndex));
    
    for ( Term v : values.get(bestAttributeIndex) ) {
        Term condition = Term.tuple(Term.sym("="), attNames.get(bestAttributeIndex), v);
        
        if ( attPartitions.get(v).size() == 0 ) {
            children.add(createLeafCondition(condition, stats));
        } else {
            Term subTree = createSubtree(attPartitions.get(v), labelIdx, attributes, attNames, values, bestAttributeIndex);
            children.add(Term.tuple(condition, subTree));
        }
    }
    
    return Term.list(children);
}

private Term createLeafCondition(Term condition, PartitionStats stats) {
    if ( includeAllLeafes && stats.leftovers.size() > 1 ) {
        return Term.tuple(condition, Term.set(stats.leftovers));
    } else {
        return Term.tuple(condition, stats.mostCommon);
    }
}

private Term createSubtree(ListTerm partition, int labelIdx, List<Integer> attributes, 
                          List<Term> attNames, List<List<Term>> values, int excludeIndex) {
    List<Integer> newAttributes = new ArrayList<>();
    for ( Integer idx : attributes ) {
        if ( idx != excludeIndex ) {
            newAttributes.add(idx);
        }
    }
    return runID3(partition, labelIdx, newAttributes, attNames, values);
}

private static class PartitionStats {
    Set<Term> leftovers = new LinkedHashSet<>();
    int maxSize = 0;
    Term mostCommon = null;
}