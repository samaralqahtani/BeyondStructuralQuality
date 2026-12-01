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

private void addItemAtIndex(int index, DragDropItem<T> item) {
    if (index == 0) {
        addItemAsFirst(item);
    } else if (index == items.size()) {
        addItemAsLast(item);
    } else {
        addItemInMiddle(index, item);
    }
}

private void addItemAsFirst(DragDropItem<T> item) {
    items.addFirst(item);
    getContent().addComponentAsFirst(item);
}

private void addItemAsLast(DragDropItem<T> item) {
    items.add(item);
    getContent().add(item);
    item.setDropAfterEnabled(true);
}

private void addItemInMiddle(int index, DragDropItem<T> item) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, item);
    getContent().addComponentAtIndex(componentIndex, item);
}

private void setupDropListeners(DragDropItem<T> item) {
    item.addDropBeforeListener(this::handleDropBefore);
    item.addDropAfterListener(this::handleDropAfter);
}

private void handleDropBefore(DropEvent dropEvent) {
    if (isValidDropEvent(dropEvent)) {
        DragDropItem<?> sourceDragDropItem = (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
        DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
        
        if (areTypesCompatible(sourceDragDropItem, targetDragDropItem)) {
            int dropPosition = items.indexOf(targetDragDropItem);
            move(dropPosition, (DragDropItem<T>) sourceDragDropItem);
        }
    }
}

private void handleDropAfter(DropEvent dropEvent) {
    if (isValidDropEvent(dropEvent)) {
        DragDropItem<?> sourceDragDropItem = (DragDropItem<?>) dropEvent.getDragSourceComponent().orElseThrow();
        DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
        
        if (areTypesCompatible(sourceDragDropItem, targetDragDropItem)) {
            int dropPosition = items.indexOf(targetDragDropItem);
            move(dropPosition + 1, (DragDropItem<T>) sourceDragDropItem);
        }
    }
}

private boolean isValidDropEvent(DropEvent dropEvent) {
    return !dropEvent.getDragSourceComponent().isEmpty();
}

private boolean areTypesCompatible(DragDropItem<?> source, DragDropItem<?> target) {
    return itemClazz.equals(target.getItem().getClass()) && 
           itemClazz.equals(source.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> item) {
    item.addDragStartListener(this::handleDragStart);
    item.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(DragStartEvent<DragDropItem<T>> dragStartEvent) {
    prepareItemsForDragging(dragStartEvent);
    dragStartEvent.getComponent().setDropActive(false);
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void prepareItemsForDragging(DragStartEvent<DragDropItem<T>> dragStartEvent) {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    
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
    items.forEach(it -> it.setDropActive(false));
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}