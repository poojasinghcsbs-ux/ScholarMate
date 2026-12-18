/** Turns an API error into { form, fields } for a form to show. */
export function describeError(error) {
  // Add the wait time unless the message already says it ("Try again in 15 minutes.").
  if (error.status === 429 && error.retryAfter && !/\d+ minute/.test(error.message)) {
    const minutes = Math.ceil(error.retryAfter / 60);
    return {
      form: `${error.message} You can try again in ${minutes} minute${minutes === 1 ? "" : "s"}.`,
      fields: {},
    };
  }
  return { form: error.message, fields: error.validationErrors || {} };
}
