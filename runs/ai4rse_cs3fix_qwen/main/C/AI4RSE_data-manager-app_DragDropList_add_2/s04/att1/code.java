public void add(int index, T item) {
    Objects.requireNonNull(item);
    validateIndex(index);
    
    if (shouldSkipAddition(index, item)) {
        return;
    }

    DragDropItem<T> constructedItem = new DragDropItem<>(item);
    addItemAtIndex(index, constructedItem);
    updateDraggable();
    
    setupDropListeners(constructedItem);
    setupDragListeners(constructedItem);
}

private void validateIndex(int index) {
    if (index < 0 || index > items.size()) {
        throw new IndexOutOfBoundsException("Index out of bounds");
    }
}

private boolean shouldSkipAddition(int index, T item) {
    return !(index == 0 || index == items.size()) && getAt(index) == item;
}

private void addItemAtIndex(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        handleAddFirst(constructedItem);
    } else if (index == items.size()) {
        handleAddLast(constructedItem);
    } else {
        handleAddMiddle(index, constructedItem);
    }
}

private void handleAddFirst(DragDropItem<T> constructedItem) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
}

private void handleAddLast(DragDropItem<T> constructedItem) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
}

private void handleAddMiddle(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(this::handleDropBefore);
    constructedItem.addDropAfterListener(this::handleDropAfter);
}

private void handleDropBefore(DropEvent<DragDropItem<T>> dropEvent) {
    if (!isValidDropEvent(dropEvent)) {
        return;
    }
    
    DragDropItem<T> sourceDragDropItem = getSourceDragDropItem(dropEvent);
    DragDropItem<T> targetDragDropItem = getTargetDragDropItem(dropEvent);
    
    if (areItemsCompatible(sourceDragDropItem, targetDragDropItem)) {
        int dropPosition = items.indexOf(targetDragDropItem);
        move(dropPosition, sourceDragDropItem);
    }
}

private void handleDropAfter(DropEvent<DragDropItem<T>> dropEvent) {
    if (!isValidDropEvent(dropEvent)) {
        return;
    }
    
    DragDropItem<T> sourceDragDropItem = getSourceDragDropItem(dropEvent);
    DragDropItem<T> targetDragDropItem = getTargetDragDropItem(dropEvent);
    
    if (areItemsCompatible(sourceDragDropItem, targetDragDropItem)) {
        int dropPosition = items.indexOf(targetDragDropItem);
        move(dropPosition + 1, sourceDragDropItem);
    }
}

private boolean isValidDropEvent(DropEvent<DragDropItem<T>> dropEvent) {
    return dropEvent.getDragSourceComponent().isPresent() && 
           dropEvent.getDragSourceComponent().orElseThrow() instanceof DragDropItem<?>;
}

private DragDropItem<T> getSourceDragDropItem(DropEvent<DragDropItem<T>> dropEvent) {
    return (DragDropItem<T>) dropEvent.getDragSourceComponent().orElseThrow();
}

private DragDropItem<T> getTargetDragDropItem(DropEvent<DragDropItem<T>> dropEvent) {
    return (DragDropItem<T>) dropEvent.getComponent();
}

private boolean areItemsCompatible(DragDropItem<T> source, DragDropItem<T> target) {
    return itemClazz.equals(target.getItem().getClass()) &&
           itemClazz.equals(source.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(this::handleDragStart);
    constructedItem.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(DragStartEvent<DragDropItem<T>> dragStartEvent) {
    prepareAllItemsForDrag();
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    disableAdjacentDropTargets(draggedIdx);
    dragStartEvent.getComponent().setDropActive(false);
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void prepareAllItemsForDrag() {
    items.forEach(it -> it.setDropActive(true));
}

private void disableAdjacentDropTargets(int draggedIdx) {
    if (draggedIdx > 0) {
        DragDropItem<T> previous = items.get(draggedIdx - 1);
        previous.setDropAfterEnabled(false);
    }
    if (draggedIdx < items.size() - 1) {
        DragDropItem<T> nextItem = items.get(draggedIdx + 1);
        nextItem.setDropBeforeEnabled(false);
    }
}

private void handleDragEnd(DragEndEvent<DragDropItem<T>> dragEndEvent) {
    resetAllItemsAfterDrag();
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}

private void resetAllItemsAfterDrag() {
    items.forEach(it -> it.setDropActive(false));
}