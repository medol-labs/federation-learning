# Build on the site's pinned CPU PyTorch engine image.
ARG ENGINE_IMAGE
FROM ${ENGINE_IMAGE}
USER root
COPY docker/aggregation/requirements-aggregation.txt /tmp/requirements-aggregation.txt
RUN pip install --no-cache-dir -r /tmp/requirements-aggregation.txt
COPY python/gemifl /workspace/app/python/gemifl
ENV PYTHONPATH=/workspace/app/python
ENTRYPOINT ["python","-m","gemifl.runtime.secure_aggregator"]
