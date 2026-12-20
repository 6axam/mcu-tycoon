if (!Array.prototype.at)
  Object.defineProperty(Array.prototype, 'at', {
    value: function (i) {
      return this[i < 0 ? this.length + i : i];
    },
  });
if (!Object.hasOwn) Object.hasOwn = (obj, key) => Object.prototype.hasOwnProperty.call(obj, key);
if (!Array.prototype.findLastIndex)
  Array.prototype.findLastIndex = function (test) {
    for (let i = this.length - 1; i >= 0; i--) if (test(this[i], i, this)) return i;
    return -1;
  };
