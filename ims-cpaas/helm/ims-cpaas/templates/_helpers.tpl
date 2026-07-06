{{- define "ims-cpaas.name" -}}
{{- default .Chart.Name .Values.nameOverride | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "ims-cpaas.fullname" -}}
{{- if .Values.fullnameOverride }}
{{- .Values.fullnameOverride | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- $name := default .Chart.Name .Values.nameOverride }}
{{- if contains $name .Release.Name }}
{{- .Release.Name | trunc 63 | trimSuffix "-" }}
{{- else }}
{{- printf "%s-%s" .Release.Name $name | trunc 63 | trimSuffix "-" }}
{{- end }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.chart" -}}
{{- printf "%s-%s" .Chart.Name .Chart.Version | replace "+" "_" | trunc 63 | trimSuffix "-" }}
{{- end }}

{{- define "ims-cpaas.labels" -}}
helm.sh/chart: {{ include "ims-cpaas.chart" . }}
{{ include "ims-cpaas.selectorLabels" . }}
{{- if .Chart.AppVersion }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}
app.kubernetes.io/managed-by: {{ .Release.Service }}
{{- with .Values.global.commonLabels }}
{{ toYaml . }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.selectorLabels" -}}
app.kubernetes.io/name: {{ include "ims-cpaas.name" . }}
app.kubernetes.io/instance: {{ .Release.Name }}
{{- end }}

{{- define "ims-cpaas.serviceLabels" -}}
{{ include "ims-cpaas.labels" . }}
{{- if .Values.service.labels }}
{{ toYaml .Values.service.labels }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.podLabels" -}}
{{ include "ims-cpaas.selectorLabels" . }}
{{- if .Chart.AppVersion }}
app.kubernetes.io/version: {{ .Chart.AppVersion | quote }}
{{- end }}
{{- with .Values.global.commonLabels }}
{{ toYaml . }}
{{- end }}
{{- with .Values.podLabels }}
{{ toYaml . }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.imagePullSecrets" -}}
{{- if .Values.global.imagePullSecrets }}
imagePullSecrets:
{{- range .Values.global.imagePullSecrets }}
  - name: {{ .name }}
{{- end }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.serviceAccountName" -}}
{{- if .Values.serviceAccount.create }}
{{- default (include "ims-cpaas.fullname" .) .Values.serviceAccount.name }}
{{- else }}
{{- default "default" .Values.serviceAccount.name }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.podSecurityContext" -}}
{{- if .Values.podSecurityContext }}
{{- toYaml .Values.podSecurityContext }}
{{- else }}
{{- toYaml .Values.global.security.podSecurityContext }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.containerSecurityContext" -}}
{{- if .Values.containerSecurityContext }}
{{- toYaml .Values.containerSecurityContext }}
{{- else }}
{{- toYaml .Values.global.security.containerSecurityContext }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.monitoringAnnotations" -}}
{{- if .Values.global.monitoring.enabled }}
prometheus.io/scrape: "true"
prometheus.io/path: "/metrics"
prometheus.io/port: "{{ .Values.service.port }}"
{{- end }}
{{- if eq .Values.global.serviceMesh.provider "linkerd" }}
linkerd.io/inject: enabled
{{- end }}
{{- if eq .Values.global.serviceMesh.provider "istio" }}
sidecar.istio.io/inject: "true"
{{- end }}
{{- end }}

{{- define "ims-cpaas.serviceMeshAnnotations" -}}
{{- if .Values.global.serviceMesh.enabled }}
{{- if eq .Values.global.serviceMesh.provider "linkerd" }}
linkerd.io/inject: enabled
{{- else if eq .Values.global.serviceMesh.provider "istio" }}
sidecar.istio.io/inject: "true"
traffic.sidecar.istio.io/includeInboundPorts: "*"
{{- end }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.ingress.annotations" -}}
{{- if .Values.ingress.annotations }}
{{- toYaml .Values.ingress.annotations }}
{{- end }}
{{- if and .Values.global.tls.enabled .Values.global.tls.certManager.enabled }}
cert-manager.io/cluster-issuer: {{ .Values.global.tls.certManager.issuer.name }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.probes" -}}
{{- $probes := .Values.probes | default dict }}
livenessProbe:
  {{- if $probes.liveness.httpGet }}
  httpGet:
    path: {{ $probes.liveness.httpGet.path }}
    port: {{ $probes.liveness.httpGet.port }}
  {{- else if $probes.liveness.tcpSocket }}
  tcpSocket:
    port: {{ $probes.liveness.tcpSocket.port }}
  {{- end }}
  initialDelaySeconds: {{ $probes.liveness.initialDelaySeconds | default 30 }}
  periodSeconds: {{ $probes.liveness.periodSeconds | default 10 }}
  timeoutSeconds: {{ $probes.liveness.timeoutSeconds | default 5 }}
  failureThreshold: {{ $probes.liveness.failureThreshold | default 3 }}
  successThreshold: {{ $probes.liveness.successThreshold | default 1 }}
readinessProbe:
  {{- if $probes.readiness.httpGet }}
  httpGet:
    path: {{ $probes.readiness.httpGet.path }}
    port: {{ $probes.readiness.httpGet.port }}
  {{- else if $probes.readiness.tcpSocket }}
  tcpSocket:
    port: {{ $probes.readiness.tcpSocket.port }}
  {{- end }}
  initialDelaySeconds: {{ $probes.readiness.initialDelaySeconds | default 20 }}
  periodSeconds: {{ $probes.readiness.periodSeconds | default 5 }}
  timeoutSeconds: {{ $probes.readiness.timeoutSeconds | default 3 }}
  failureThreshold: {{ $probes.readiness.failureThreshold | default 2 }}
  successThreshold: {{ $probes.readiness.successThreshold | default 1 }}
{{- if $probes.startup }}
startupProbe:
  {{- if $probes.startup.httpGet }}
  httpGet:
    path: {{ $probes.startup.httpGet.path }}
    port: {{ $probes.startup.httpGet.port }}
  {{- else if $probes.startup.tcpSocket }}
  tcpSocket:
    port: {{ $probes.startup.tcpSocket.port }}
  {{- end }}
  initialDelaySeconds: {{ $probes.startup.initialDelaySeconds | default 10 }}
  periodSeconds: {{ $probes.startup.periodSeconds | default 5 }}
  timeoutSeconds: {{ $probes.startup.timeoutSeconds | default 3 }}
  failureThreshold: {{ $probes.startup.failureThreshold | default 30 }}
  successThreshold: {{ $probes.startup.successThreshold | default 1 }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.envFrom" -}}
envFrom:
{{- range .Values.envFrom }}
  - {{ toYaml . | nindent 4 }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.volumes" -}}
volumes:
{{- include "ims-cpaas.volumeList" . }}
{{- end }}

{{- define "ims-cpaas.volumeList" -}}
{{- range .Values.volumes }}
  - {{ toYaml . | nindent 4 }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.volumeMounts" -}}
volumeMounts:
{{- include "ims-cpaas.volumeMountList" . }}
{{- end }}

{{- define "ims-cpaas.volumeMountList" -}}
{{- range .Values.volumeMounts }}
  - {{ toYaml . | nindent 4 }}
{{- end }}
{{- end }}

{{- define "ims-cpaas.servicePorts" -}}
ports:
  - name: http
    containerPort: {{ .Values.service.port }}
    protocol: TCP
{{- if .Values.service.extraPorts }}
{{- range .Values.service.extraPorts }}
  - name: {{ .name }}
    containerPort: {{ .targetPort | default .port }}
    protocol: {{ default "TCP" .protocol }}
{{- end }}
{{- end }}
{{- end }}
