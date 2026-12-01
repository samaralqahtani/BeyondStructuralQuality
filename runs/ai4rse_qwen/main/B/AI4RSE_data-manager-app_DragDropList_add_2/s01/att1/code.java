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
        handleAddFirst(item);
    } else if (index == items.size()) {
        handleAddLast(item);
    } else {
        handleAddMiddle(index, item);
    }
}

private void handleAddFirst(DragDropItem<T> item) {
    items.addFirst(item);
    getContent().addComponentAsFirst(item);
}

private void handleAddLast(DragDropItem<T> item) {
    items.add(item);
    getContent().add(item);
    item.setDropAfterEnabled(true);
}

private void handleAddMiddle(int index, DragDropItem<T> item) {
    DragDropItem<T> currentItemAtTheIndex = items.get(index);
    int componentIndex = getContent().indexOf(currentItemAtTheIndex);
    items.add(index, item);
    getContent().addComponentAtIndex(componentIndex, item);
}

private void setupDropListeners(DragDropItem<T> item) {
    item.addDropBeforeListener(event -> handleDropEvent(event, 0));
    item.addDropAfterListener(event -> handleDropEvent(event, 1));
}

private void handleDropEvent(DropEvent<DragDropItem<T>> event, int offset) {
    if (event.getDragSourceComponent().isEmpty()) {
        return;
    }
    
    if (isValidDropOperation(event)) {
        DragDropItem<T> sourceDragDropItem = (DragDropItem<T>) event.getDragSourceComponent().orElseThrow();
        DragDropItem<T> targetDragDropItem = (DragDropItem<T>) event.getComponent();
        int dropPosition = items.indexOf(targetDragDropItem);
        move(dropPosition + offset, sourceDragDropItem);
    }
}

private boolean isValidDropOperation(DropEvent<DragDropItem<T>> event) {
    return event.getDragSourceComponent().orElseThrow() instanceof DragDropItem<?> sourceDragDropItem
            && event.getComponent() instanceof DragDropItem<?> targetDragDropItem
            && itemClazz.equals(targetDragDropItem.getItem().getClass())
            && itemClazz.equals(sourceDragDropItem.getItem().getClass());
}

private void setupDragListeners(DragDropItem<T> item) {
    item.addDragStartListener(this::handleDragStart);
    item.addDragEndListener(this::handleDragEnd);
}

private void handleDragStart(DragStartEvent<DragDropItem<T>> event) {
    items.forEach(it -> it.setDropActive(true));
    int draggedIdx = items.indexOf(event.getComponent());
    
    if (draggedIdx > 0) {
        DragDropItem<T> previous = items.get(draggedIdx - 1);
        previous.setDropAfterEnabled(false);
    }
    
    if (draggedIdx < items.size() - 1) {
        DragDropItem<T> nextItem = items.get(draggedIdx + 1);
        nextItem.setDropBeforeEnabled(false);
    }
    
    event.getComponent().setDropActive(false);
    event.getComponent().setClassName(INVISIBLE_CSS, true);
}

private void handleDragEnd(DragEndEvent<DragDropItem<T>> event) {
    items.forEach(it -> it.setDropActive(false));
    event.getComponent().setClassName(INVISIBLE_CSS, false);
    updateDropTargets();
}