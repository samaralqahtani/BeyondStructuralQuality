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
        addAsFirst(constructedItem);
    } else if (index == items.size()) {
        addAsLast(constructedItem);
    } else {
        addAtSpecificIndex(index, constructedItem);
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

private void addAtSpecificIndex(int index, DragDropItem<T> constructedItem) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, constructedItem);
    getContent().addComponentAtIndex(componentIndex, constructedItem);
}

private void setupDropListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDropBeforeListener(dropEvent -> handleDropEvent(dropEvent, constructedItem, 0));
    constructedItem.addDropAfterListener(dropEvent -> handleDropEvent(dropEvent, constructedItem, 1));
}

private void handleDropEvent(DropEvent dropEvent, DragDropItem<T> targetItem, int offset) {
    if (dropEvent.getDragSourceComponent().isEmpty()) {
        return;
    }

    var dragSourceComponent = dropEvent.getDragSourceComponent().orElseThrow();
    
    if (isValidDropOperation(dragSourceComponent, dropEvent.getComponent(), targetItem)) {
        DragDropItem<?> sourceDragDropItem = (DragDropItem<?>) dragSourceComponent;
        var dropPosition = items.indexOf(targetItem);
        move(dropPosition + offset, (DragDropItem<T>) sourceDragDropItem);
    }
}

private boolean isValidDropOperation(Component dragSourceComponent, Component dropTargetComponent, 
                                    DragDropItem<T> targetItem) {
    return dragSourceComponent instanceof DragDropItem<?> sourceDragDropItem
            && dropTargetComponent instanceof DragDropItem<?>
            && itemClazz.equals(targetItem.getItem().getClass())
            && itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> constructedItem) {
    constructedItem.addDragStartListener(this::handleDragStart);
    constructedItem.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(DragStartEvent dragStartEvent) {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(dragStartEvent.getComponent());
    
    updateAdjacentItems(draggedIdx);
    dragStartEvent.getComponent().setDropActive(false);
    dragStartEvent.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void updateAdjacentItems(int draggedIdx) {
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
    items.forEach(it -> it.setDropActive(false));
    dragEndEvent.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}