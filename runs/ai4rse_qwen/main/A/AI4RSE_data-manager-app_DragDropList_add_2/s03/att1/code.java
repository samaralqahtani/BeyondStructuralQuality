public void add(int index, T item) {
    Objects.requireNonNull(item);
    validateIndex(index);
    
    if (shouldSkipAddition(index, item)) {
        return;
    }

    DragDropItem<T> constructedItem = createAndConfigureItem(item);
    insertItemAtPosition(index, constructedItem);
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

private DragDropItem<T> createAndConfigureItem(T item) {
    return new DragDropItem<>(item);
}

private void insertItemAtPosition(int index, DragDropItem<T> constructedItem) {
    if (index == 0) {
        addAsFirst(constructedItem);
    } else if (index == items.size()) {
        addAsLast(constructedItem);
    } else {
        addAtMiddle(index, constructedItem);
    }
}

private void addAsFirst(DragDropItem<T> constructedItem) {
    items.addFirst(constructedItem);
    getContent().addComponentAsFirst(constructedItem);
}

private void addAsLast(DragDropItem<T> constructedItem) {
    items.add(constructedItem);
    getContent().add(constructedItem);
    constructedItem.setDropAfterEnabled(true);
}

private void addAtMiddle(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropBefore(dropEvent, constructedItem));
    constructedItem.addDropAfterListener(dropEvent -> handleDropAfter(dropEvent, constructedItem));
}

private void handleDropBefore(DropEvent dropEvent, DragDropItem<T> constructedItem) {
    if (!isValidDropEvent(dropEvent)) {
        return;
    }
    
    DragDropItem<?> sourceDragDropItem = getSourceDragDropItem(dropEvent);
    DragDropItem<?> targetDragDropItem = getTargetDragDropItem(dropEvent);
    
    if (areItemsCompatible(sourceDragDropItem, targetDragDropItem)) {
        int dropPosition = items.indexOf(targetDragDropItem);
        move(dropPosition, (DragDropItem<T>) sourceDragDropItem);
    }
}

private void handleDropAfter(DropEvent dropEvent, DragDropItem<T> constructedItem) {
    if (!isValidDropEvent(dropEvent)) {
        return;
    }
    
    DragDropItem<?> sourceDragDropItem = getSourceDragDropItem(dropEvent);
    DragDropItem<?> targetDragDropItem = getTargetDragDropItem(dropEvent);
    
    if (areItemsCompatible(sourceDragDropItem, targetDragDropItem)) {
        int dropPosition = items.indexOf(targetDragDropItem);
        move(dropPosition + 1, (DragDropItem<T>) sourceDragDropItem);
    }
}

private boolean isValidDropEvent(DropEvent dropEvent) {
    return !dropEvent.getDragSourceComponent().isEmpty() 
           && dropEvent.getDragSourceComponent().orElseThrow() instanceof DragDropItem<?>;
}

private DragDropItem<?> getSourceDragDropItem(DropEvent dropEvent) {
    return (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
}

private DragDropItem<?> getTargetDragDropItem(DropEvent dropEvent) {
    return (DragDropItem<?>) dropEvent.getComponent();
}

private boolean areItemsCompatible(DragDropItem<?> source, DragDropItem<?> target) {
    return itemClazz.equals(target.getItem().getClass()) 
           && itemClazz.equals(source.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(this::handleDragStart);
    constructedItem.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(DragStartEvent dragStartEvent) {
    activateAllDropTargets();
    
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    disableAdjacentDropTargets(draggedIdx);
    
    dragStartEvent.getComponent().setDropActive(false);
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void activateAllDropTargets() {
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

private void handleDragEnd(DragEndEvent dragEndEvent) {
    deactivateAllDropTargets();
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}

private void deactivateAllDropTargets() {
    items.forEach(it -> it.setDropActive(false));
}