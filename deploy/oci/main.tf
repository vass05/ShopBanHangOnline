terraform {
  required_version = ">= 1.3"
  required_providers {
    oci = {
      source  = "oracle/oci"
      version = ">= 6.0, < 9.0"
    }
  }
}

variable "tenancy_ocid" {}
variable "compartment_ocid" {}
variable "region" {}

provider "oci" {
  region = var.region
}

variable "admin_ipv4" {
  type        = string
  description = "Your public IPv4 address for SSH, without /32."
  validation {
    condition     = can(cidrnetmask(format("%s/32", var.admin_ipv4))) && var.admin_ipv4 != "0.0.0.0"
    error_message = "Enter one IPv4 address, without a network prefix."
  }
}

variable "ad_number" {
  default     = 1
  description = "Availability domain number in the home region. Change before initial creation if capacity is unavailable."
}

data "oci_identity_region_subscriptions" "regions" {
  tenancy_id = var.tenancy_ocid
}
data "oci_identity_availability_domains" "ads" {
  compartment_id = var.compartment_ocid
}
locals {
  shape = "VM.Standard.A1.Flex"
  home  = one([for r in data.oci_identity_region_subscriptions.regions.region_subscriptions : r.region_name if r.is_home_region])
}

data "oci_core_images" "ubuntu" {
  compartment_id   = var.compartment_ocid
  operating_system = "Canonical Ubuntu"
  shape            = local.shape
  state            = "AVAILABLE"
  sort_by          = "TIMECREATED"
  sort_order       = "DESC"
  filter {
    name   = "display_name"
    values = ["^Canonical-Ubuntu-24[.]04-.*"]
    regex  = true
  }
}

resource "oci_core_vcn" "app" {
  compartment_id = var.compartment_ocid
  display_name   = "helishop-staging"
  cidr_blocks    = ["10.52.0.0/16"]
  lifecycle {
    precondition {
      condition     = local.home == var.region
      error_message = "Use the home region for Always Free."
    }
  }
}

resource "oci_core_internet_gateway" "gateway" {
  compartment_id = var.compartment_ocid
  vcn_id         = oci_core_vcn.app.id
  enabled        = true
}

resource "oci_core_route_table" "web" {
  compartment_id = var.compartment_ocid
  vcn_id         = oci_core_vcn.app.id
  route_rules {
    destination       = "0.0.0.0/0"
    destination_type  = "CIDR_BLOCK"
    network_entity_id = oci_core_internet_gateway.gateway.id
  }
}

resource "oci_core_security_list" "web" {
  compartment_id = var.compartment_ocid
  vcn_id         = oci_core_vcn.app.id
  egress_security_rules {
    protocol    = "all"
    destination = "0.0.0.0/0"
  }
  dynamic "ingress_security_rules" {
    for_each = toset(["22", "80", "443"])
    content {
      protocol = "6"
      source   = ingress_security_rules.value == "22" ? format("%s/32", var.admin_ipv4) : "0.0.0.0/0"
      tcp_options {
        min = tonumber(ingress_security_rules.value)
        max = tonumber(ingress_security_rules.value)
      }
    }
  }
  ingress_security_rules {
    protocol = "1"
    source   = "0.0.0.0/0"
    icmp_options {
      type = 3
      code = 4
    }
  }
}

resource "oci_core_subnet" "web" {
  compartment_id    = var.compartment_ocid
  vcn_id            = oci_core_vcn.app.id
  cidr_block        = "10.52.1.0/24"
  security_list_ids = [oci_core_security_list.web.id]
  route_table_id    = oci_core_route_table.web.id
}

resource "oci_core_instance" "app" {
  compartment_id      = var.compartment_ocid
  availability_domain = data.oci_identity_availability_domains.ads.availability_domains[var.ad_number - 1].name
  display_name        = "helishop-staging"
  shape               = local.shape
  shape_config {
    ocpus         = 2
    memory_in_gbs = 12
  }
  source_details {
    source_type             = "image"
    source_id               = data.oci_core_images.ubuntu.images[0].id
    boot_volume_size_in_gbs = 50
    boot_volume_vpus_per_gb = 10
  }
  create_vnic_details {
    subnet_id        = oci_core_subnet.web.id
    assign_public_ip = true
  }
  metadata = {
    ssh_authorized_keys = trimspace(file("helishop_oci.pub"))
    user_data           = filebase64("cloud-init.yaml")
  }
  lifecycle {
    prevent_destroy = true
    ignore_changes  = [source_details[0].source_id, metadata["user_data"]]
  }
}

output "public_ip" {
  value = oci_core_instance.app.public_ip
}
