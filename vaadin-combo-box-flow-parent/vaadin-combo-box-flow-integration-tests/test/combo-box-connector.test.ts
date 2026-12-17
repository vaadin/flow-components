import { expect } from 'chai';
import { fixtureSync, nextFrame } from '@vaadin/testing-helpers';
import { sendKeys } from '@web/test-runner-commands';
import { comboBoxConnector, FlowComboBox, init } from './shared.ts';
import '@vaadin/combo-box';
import * as sinon from 'sinon';

describe('combo-box connector', () => {
  let comboBox: FlowComboBox;

  beforeEach(() => {
    comboBox = fixtureSync('<vaadin-combo-box></vaadin-combo-box>');
    init(comboBox);
  });

  it('should not reinitialize the connector', () => {
    const connector = comboBox.$connector;
    comboBoxConnector.initLazy(comboBox);
    expect(comboBox.$connector).to.equal(connector);
  });

  it('should not throw when initialized while opened', () => {
    // When a combo box is made visible and opened in the same round-trip,
    // initLazy runs while it is already opened. Assigning the data provider
    // then triggers a first-page load that calls back into the connector,
    // before `$connector` has even been assigned on the combo box.
    comboBox = fixtureSync('<vaadin-combo-box opened></vaadin-combo-box>');
    expect(() => init(comboBox)).to.not.throw();
  });

  describe('pending requests', () => {
    let dataProviderController: FlowComboBox['__dataProviderController'];

    beforeEach(() => {
      dataProviderController = comboBox.__dataProviderController;
    });

    it('should be populated when the controller loads a page', () => {
      dataProviderController.loadFirstPage();

      expect(dataProviderController.rootCache.pendingRequests[0]).to.be.a('function');
    });

    it('should be cleared by $connector.confirm when items are cached', () => {
      dataProviderController.loadFirstPage();

      comboBox.$connector.set(0, [{ key: '1', label: 'one' }], '');
      comboBox.$connector.confirm(1, '');

      expect(dataProviderController.rootCache.pendingRequests[0]).to.be.undefined;
    });

    it('should be cleared by $connector.reset', () => {
      dataProviderController.loadFirstPage();
      expect(dataProviderController.rootCache.pendingRequests[0]).to.be.a('function');

      comboBox.$connector.reset();

      expect(dataProviderController.rootCache.pendingRequests).to.deep.equal({});
    });

    describe('with filter debouncing', () => {
      let clock: sinon.SinonFakeTimers;

      beforeEach(() => {
        clock = sinon.useFakeTimers({
          toFake: ['setTimeout', 'clearTimeout']
        });
      });

      afterEach(() => {
        clock.restore();
      });

      it('should be populated only after the debounce timeout', () => {
        comboBox.filter = 'a';
        dataProviderController.loadFirstPage();

        const requestsDuringDebounce = dataProviderController.rootCache.pendingRequests;
        expect(Object.keys(requestsDuringDebounce)).to.have.lengthOf(1);

        clock.tick(500);

        expect(dataProviderController.rootCache.pendingRequests[0]).to.be.a('function');
      });

      it('should not be resolved by a stale-filter $connector.confirm after the filter changed', () => {
        // Filter "a" — controller schedules a fetch, debouncer fires, "a" is sent to the server.
        comboBox.filter = 'a';
        dataProviderController.loadFirstPage();
        clock.tick(500);

        // User types "b" while the "a" response is still in flight; the connector
        // synchronously moves on to "b".
        comboBox.filter = 'b';
        dataProviderController.loadFirstPage();

        // Late response for filter "a" arrives — must be dropped because the
        // connector has already advanced to "b".
        comboBox.$connector.set(0, [{ key: '1', label: 'a-one' }], 'a');
        comboBox.$connector.confirm(1, 'a');

        expect(dataProviderController.rootCache.pendingRequests[0]).to.be.a('function');
      });
    });
  });

  describe('filter debouncing', () => {
    let clock: sinon.SinonFakeTimers;

    beforeEach(() => {
      clock = sinon.useFakeTimers({
        toFake: ['setTimeout', 'clearTimeout']
      });
      comboBox.inputElement.focus();
    });

    afterEach(() => {
      clock.restore();
    });

    it('should debounce filter requests with default timeout', async () => {
      await sendKeys({ type: 'a' });
      expect(comboBox.$server.setViewportRange).to.be.not.called;
      clock.tick(500);
      expect(comboBox.$server.setViewportRange).to.be.calledOnce;

      comboBox.$server.setViewportRange.resetHistory();

      await sendKeys({ type: 'b' });
      clock.tick(250);
      await sendKeys({ type: 'c' });
      clock.tick(250);
      expect(comboBox.$server.setViewportRange).to.be.not.called;
      clock.tick(250);
      expect(comboBox.$server.setViewportRange).to.be.calledOnce;
    });

    it('should debounce filter requests with custom timeout', async () => {
      comboBox._filterTimeout = 1000;

      await sendKeys({ type: 'a' });
      expect(comboBox.$server.setViewportRange).to.be.not.called;
      clock.tick(500);
      expect(comboBox.$server.setViewportRange).to.be.not.called;
      clock.tick(500);
      expect(comboBox.$server.setViewportRange).to.be.calledOnce;
    });

    it('should cancel filter request when the connector is reset', async () => {
      await sendKeys({ type: 'test' });
      expect(comboBox.$server.setViewportRange).to.be.not.called;

      comboBox.$connector.reset();
      clock.tick(600);

      // Reset triggers a single fresh fetch; the cancelled debounced fetch
      // must not also fire.
      expect(comboBox.$server.setViewportRange).to.be.calledOnce;
    });
  });

  describe('client-side filtering', () => {
    const items = [
      { key: '1', label: 'Item 1' },
      { key: '11', label: 'Item 11' }
    ];

    beforeEach(() => {
      comboBox._clientSideFilter = true;
      comboBox.itemValuePath = 'key';
      comboBox.inputElement.focus();
    });

    it('should not reset the data communicator when typing while the first page is loading', async () => {
      comboBox.opened = true;
      await nextFrame();
      await sendKeys({ type: 'Item 11' });

      expect(comboBox.$server.setViewportRange).to.be.calledOnce;
      expect(comboBox.$server.resetDataCommunicator).to.be.not.called;

      comboBox.$connector.set(0, items, '');
      comboBox.$connector.confirm(1, '');
      await sendKeys({ press: 'Enter' });

      expect(comboBox.selectedItem).to.deep.equal(items[1]);
    });

    it('should finish loading when opened after the filter was deleted before the response', async () => {
      comboBox.autoOpenDisabled = true;
      await sendKeys({ type: 'x' });
      // Discards the pending page, so the empty response has nothing to resolve
      await sendKeys({ press: 'Backspace' });
      comboBox.$connector.set(0, [], '');
      comboBox.$connector.confirm(1, '');
      comboBox.$server.resetDataCommunicator.resetHistory();

      await sendKeys({ press: 'ArrowDown' });
      expect(comboBox.$server.resetDataCommunicator).to.be.calledOnce;

      comboBox.$connector.set(0, [], '');
      comboBox.$connector.confirm(2, '');
      expect(comboBox.loading).to.be.false;
    });
  });

  describe('data communicator reset', () => {
    beforeEach(async () => {
      // Load the first page, like the server responds to the request
      comboBox.opened = true;
      await nextFrame();
      const items = Array.from({ length: comboBox.pageSize }, (_, i) => ({ key: `${i}`, label: `Item ${i}` }));
      comboBox.$connector.updateSize(200);
      comboBox.$connector.set(0, items, '');
      comboBox.$connector.confirm(1, '');
      comboBox.opened = false;
      await nextFrame();
      comboBox.$server.setViewportRange.resetHistory();
    });

    it('should reset the data communicator when reopened after the web component cleared its cache', async () => {
      comboBox.clearCache();

      comboBox.opened = true;
      await nextFrame();

      expect(comboBox.$server.resetDataCommunicator).to.be.calledOnce;
    });

    it('should not reset the data communicator when loading another page', async () => {
      comboBox.inputElement.focus();
      comboBox.opened = true;
      await nextFrame();

      // Highlights the last item, which scrolls to the last page
      await sendKeys({ press: 'ArrowUp' });
      await nextFrame();

      expect(comboBox.$server.setViewportRange).to.be.called;
      expect(comboBox.$server.resetDataCommunicator).to.be.not.called;
    });

    it('should not reset the data communicator when reopened after the connector is reset', async () => {
      comboBox.$connector.reset();

      comboBox.opened = true;
      await nextFrame();

      expect(comboBox.$server.resetDataCommunicator).to.be.not.called;
    });

    it('should not reset the data communicator when the connector is reset while opened', async () => {
      comboBox.opened = true;
      await nextFrame();
      comboBox.$server.setViewportRange.resetHistory();

      comboBox.$connector.reset();

      expect(comboBox.$server.setViewportRange).to.be.calledOnce;
      expect(comboBox.$server.resetDataCommunicator).to.be.not.called;
    });

    describe('with filter debouncing', () => {
      let clock: sinon.SinonFakeTimers;

      beforeEach(() => {
        clock = sinon.useFakeTimers({
          toFake: ['setTimeout', 'clearTimeout']
        });
      });

      afterEach(() => {
        clock.restore();
      });

      it('should reset the data communicator when filtering', async () => {
        comboBox.opened = true;
        await nextFrame();

        comboBox.filter = 'a';
        clock.tick(500);

        expect(comboBox.$server.setViewportRange).to.be.calledWith(0, comboBox.pageSize, 'a');
        expect(comboBox.$server.resetDataCommunicator).to.be.calledOnce;
      });
    });
  });
});
