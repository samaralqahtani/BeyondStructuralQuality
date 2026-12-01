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
        handleAddAtPosition(index, constructedItem);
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

private void handleAddAtPosition(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropEvent(dropEvent, 0));
    constructedItem.addDropAfterListener(dropEvent -> handleDropEvent(dropEvent, 1));
}

private void handleDropEvent(com.vaadin.flow.component.dnd.DropEvent dropEvent, int positionOffset) {
    if (dropEvent.getDragSourceComponent().isEmpty()) {
        return;
    }
    
    if (isValidDropEvent(dropEvent)) {
        DragDropItem<?> targetDragDropItem = (DragDropItem<?>) dropEvent.getComponent();
        var dropPosition = items.indexOf(targetDragDropItem);
        DragDropItem<T> sourceDragDropItem = (DragDropItem<T>) dropEvent.getDragSourceComponent().orElseThrow();
        move(dropPosition + positionOffset, sourceDragDropItem);
    }
}

private boolean isValidDropEvent(com.vaadin.flow.component.dnd.DropEvent dropEvent) {
    Object sourceComponent = dropEvent.getDragSourceComponent().orElseThrow();
    Object targetComponent = dropEvent.getComponent();
    
    if (!(sourceComponent instanceof DragDropItem<?> sourceDragDropItem) ||
        !(targetComponent instanceof DragDropItem<?> targetDragDropItem)) {
        return false;
    }
    
    return itemClazz.equals(targetDragDropItem.getItem().getClass()) &&
           itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(this::handleDragStart);
    constructedItem.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(com.vaadin.flow.component.dnd.DragStartEvent dragStartEvent) {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    
    updateAdjacentItemsDropState(draggedIdx);
    dragStartEvent.getComponent().setDropActive(false);
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void updateAdjacentItemsDropState(int draggedIdx) {
    if (draggedIdx > 0) {
        DragDropItem<T> previous = items.get(draggedIdx - 1);
        previous.setDropAfterEnabled(false);
    }
    if (draggedIdx < items.size() - 1) {
        DragDropItem<T> nextItem = items.get(draggedIdx + 1);
        nextItem.setDropBeforeEnabled(false);
    }
}

private void handleDragEnd(com.vaadin.flow.component.dnd.DragEndEvent dragEndEvent) {
    items.forEach(it -> it.setDropActive(false));
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}