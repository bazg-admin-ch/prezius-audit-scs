const mock = () => {
  let storage: { [key: string]: string } = {};
  return {
    getItem: (key: string) => (key in storage ? storage[key] : null),
    setItem: (key: string, value: string) => (storage[key] = value || ''),
    removeItem: (key: string) => delete storage[key],
    clear: () => (storage = {})
  };
};

Object.defineProperty(window, 'localStorage', { value: mock() });
Object.defineProperty(window, 'sessionStorage', { value: mock() });
Object.defineProperty(window, 'scrollIntoView', { value: mock() });
Object.defineProperty(window, 'getComputedStyle', {
  value: () => ['-webkit-appearance']
});
Object.defineProperty(window, 'matchMedia', {
  writable: true,
  value: jest.fn().mockImplementation(query => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: jest.fn(),
    removeListener: jest.fn(),
    addEventListener: jest.fn(),
    removeEventListener: jest.fn(),
    dispatchEvent: jest.fn()
  }))
});
Object.defineProperty(window, 'ResizeObserver', {
  configurable: true,
  value: class implements ResizeObserver {
    constructor(_callback: ResizeObserverCallback) {}

    disconnect(): void {}

    observe(_target: Element, _options?: ResizeObserverOptions): void {}

    unobserve(_target: Element): void {}
  }
});
Object.defineProperty(globalThis, 'structuredClone', {
  configurable: true,
  value: <T>(value: T): T => (value === undefined ? value : (JSON.parse(JSON.stringify(value)) as T))
});
(window as any).HTMLElement.prototype.scrollIntoView = function () {};
