import { expect } from 'chai';
import { fixtureSync } from '@vaadin/testing-helpers';
import sinon from 'sinon';
import './env-setup.js';
import '@vaadin/context-menu/src/vaadin-context-menu.js';
import type { ContextMenu } from '@vaadin/context-menu/src/vaadin-context-menu.js';
import {
  init,
  openMenu,
  removeConnector
} from '../frontend/generated/jar-resources/vaadin-context-menu/contextMenuTargetConnector.ts';
import type { ContextMenuTarget } from '../frontend/generated/jar-resources/vaadin-context-menu/vaadin-context-menu-target-types.js';

describe('context menu target connector', () => {
  let target: ContextMenuTarget;
  let beforeOpenSpy: sinon.SinonSpy;

  // The connector adds its listener once the menu element is defined
  const initAndListen = async (openOn: string) => {
    init(target, openOn);
    await customElements.whenDefined('vaadin-context-menu');
  };

  beforeEach(() => {
    target = fixtureSync('<div></div>') as ContextMenuTarget;
    beforeOpenSpy = sinon.spy();
    target.addEventListener('vaadin-context-menu-before-open', beforeOpenSpy);
  });

  it('should notify the server when the open-on event fires', async () => {
    await initAndListen('click');

    target.click();

    expect(beforeOpenSpy.calledOnce).to.be.true;
  });

  it('should keep one connector and one listener when initialized again', async () => {
    await initAndListen('click');
    const connector = target.$contextMenuTargetConnector;

    await initAndListen('click');
    target.click();

    expect(target.$contextMenuTargetConnector).to.equal(connector);
    expect(beforeOpenSpy.calledOnce).to.be.true;
  });

  it('should stop notifying after the connector is removed', async () => {
    await initAndListen('click');

    removeConnector(target);
    target.click();

    expect(target.$contextMenuTargetConnector).to.be.undefined;
    expect(beforeOpenSpy.called).to.be.false;
  });

  it('should ignore removing the connector from a target without one', () => {
    expect(() => removeConnector(target)).not.to.throw();
  });

  it('should open the menu with the event that opened it', async () => {
    const contextMenu = fixtureSync('<vaadin-context-menu></vaadin-context-menu>') as ContextMenu;
    const openStub = sinon.stub(contextMenu, 'open');
    await initAndListen('click');
    target.click();

    openMenu(target, contextMenu);

    expect(openStub.calledOnce).to.be.true;
    expect(openStub.firstCall.args[0]).to.be.instanceOf(MouseEvent);
  });
});
