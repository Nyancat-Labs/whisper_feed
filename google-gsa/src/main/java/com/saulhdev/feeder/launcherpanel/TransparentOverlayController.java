package com.saulhdev.feeder.launcherpanel;

final class TransparentOverlayController implements PanelController {

    private final OverlayController overlayController;

    TransparentOverlayController(OverlayController overlayControllerVar) {
        this.overlayController = overlayControllerVar;
    }

    @Override
    public void onPanelDragged() {

    }

    @Override
    public void startPanelDrag() {
    }

    @Override
    public void setPanelEnabled(boolean enabled) {
    }

    @Override
    public void openPanel() {
        this.overlayController.setFocusable(true);
        this.overlayController.setWindowAlpha(1.0f);
        setState(PanelState.OPEN_AS_LAYER); // Todo: PanelState.uoh was default
    }

    @Override
    public void closePanel() {
        this.overlayController.setVisible(false);
        setState(PanelState.CLOSED); // Todo: PanelState.uoe was default
        this.overlayController.slidingPanelLayout.panelController = this.overlayController.panelController;
    }

    private void setState(PanelState newState) {
        if (overlayController.panelState != newState) overlayController.setState(newState);
    }

    @Override
    public void setPanelPosition(float position) {
    }

    @Override
    public boolean canInterceptTouchEvents() {
        return true;
    }
}
